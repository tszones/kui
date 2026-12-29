import { existsSync, readdirSync, rmdirSync, rmSync, unlinkSync } from "node:fs";
import { dirname, join } from "node:path";
import { commitChanges, type FileChange } from "./install";
import { inspectDestination, parseTarget } from "./paths";
import type { RegistryItem } from "./registry";
import { sha256 } from "./text";
import { themeTarget } from "./theme";

/**
 * What was installed, one file per item: `.kui/button.json`, `.kui/icon/search.json`. Two branches that add different
 * components never touch the same file, so git has nothing to merge.
 */
export const recordDirectory = ".kui";

/**
 * `KuiThemeDefaults.kt` as it was installed, with a theme that the project chose. The registry has only its own, and an
 * update merges with the version that was installed. It is not `.kt`, so that no formatter changes it.
 */
export const themeOriginalPath = `${recordDirectory}/theme.txt`;

/** An item cannot have this name, because of the underscore. */
const journalName = "unfinished_update.json";

export type ItemRecord = {
  /** Version of the registry at the time. Only for people who read the file. */
  version: string;
  /** Target of a file -> SHA-256 of what the registry had, before the package was changed. */
  files: Map<string, string>;
};

export type Records = {
  items: Map<string, ItemRecord>;
  /** Exact bytes of the records selected for add, before replaying any unfinished update. */
  originals?: Map<string, Buffer>;
  /** Records that exist and cannot be used, by item name. */
  damaged: Map<string, string>;
  /** The content of `themeOriginalPath`. */
  themeOriginal: { sha256: string; text: string } | null;
  /** Whether there is a record of anything. */
  exists: boolean;
  /** An update that was killed. The records already say which of its files got there. */
  unfinished: Journal | null;
};

/** Exists while an update replaces files, so that the next command knows which of them got there if it is killed. */
export type Journal = { /** Version of the registry that the update installs. */ version: string; files: JournalEntry[] };
export type JournalEntry = {
  /** Relative to the project, with forward slashes. */
  path: string;
  temp: string;
  /** SHA-256 of the bytes that the update writes to `path`. */
  after: string;
  /** What the record says once the file is there. */
  item?: string;
  target?: string;
  installed?: string;
};

const itemFile = /^((?:icon\/)?[a-z0-9][a-z0-9-]{0,63})\.json$/;
/** What `tempName` makes. */
const stagedName = /^\.kui-[0-9a-f-]{36}\.tmp$/;
const digest = /^[0-9a-f]{64}$/;

export const recordPath = (item: string) => `${recordDirectory}/${item}.json`;
export const journalPath = `${recordDirectory}/${journalName}`;

export function encodeRecord({ version, files }: ItemRecord): Buffer {
  // One file per line and always in the same order, so a diff shows what changed.
  const sorted = Object.fromEntries([...files].sort(([one], [other]) => (one < other ? -1 : 1)));
  return Buffer.from(`${JSON.stringify({ version, files: sorted }, null, 2)}\n`);
}

function decodeRecord(text: string): ItemRecord {
  const value = JSON.parse(text) as { version?: unknown; files?: unknown } | null;
  if (typeof value !== "object" || !value || typeof value.version !== "string" || typeof value.files !== "object" || !value.files) {
    throw new Error('it needs "version" and "files"');
  }
  const files = new Map<string, string>();
  for (const [target, installed] of Object.entries(value.files)) {
    parseTarget(target);
    if (typeof installed !== "string" || !digest.test(installed)) throw new Error(`${target} has no valid SHA-256`);
    files.set(target, installed);
  }
  return { version: value.version, files };
}

/** Never fails because of what is in `.kui`: a record that cannot be read is the same as none. */
export function readRecords(projectRoot: string, adding?: RegistryItem[]): Records {
  const records: Records = { items: new Map(), damaged: new Map(), themeOriginal: null, exists: false, unfinished: null };
  const root = join(projectRoot, recordDirectory);
  if (!existsSync(root)) return records;
  const only = adding && new Set(adding.map(({ name }) => name));
  if (only) records.originals = new Map();
  const read = (path: string) => inspectDestination(projectRoot, path.split("/")).existing;
  for (const directory of ["", "icon/"]) {
    if (!existsSync(join(root, directory))) continue;
    for (const name of readdirSync(join(root, directory)).sort()) {
      const item = `${directory}${name}`.match(itemFile)?.[1];
      if (!item) continue;
      records.exists = true;
      if (only && !only.has(item)) continue;
      try {
        const bytes = read(recordPath(item));
        records.items.set(item, decodeRecord(bytes?.toString("utf8") ?? ""));
        if (bytes) records.originals?.set(item, bytes);
      } catch (error) {
        records.damaged.set(item, (error as Error).message);
      }
    }
  }
  const original = read(themeOriginalPath)?.toString("utf8").replaceAll("\r\n", "\n");
  if (original !== undefined) records.themeOriginal = { sha256: sha256(original), text: original };
  try {
    const text = read(journalPath)?.toString("utf8");
    if (text !== undefined) records.unfinished = decodeJournal(text);
  } catch {
    // Killed while writing it, so no file of the project was touched yet.
    records.unfinished = { version: "", files: [] };
  }
  for (const { path, after, item, target, installed } of records.unfinished?.files ?? []) {
    if (!item || !target || !installed) continue;
    const { existing } = inspectDestination(projectRoot, path.split("/"));
    if (!existing || sha256(existing) !== after) continue;
    const files = records.items.get(item)?.files ?? new Map<string, string>();
    records.items.set(item, { version: records.unfinished!.version, files: files.set(target, installed) });
  }
  return records;
}

export const encodeJournal = (journal: Journal) => Buffer.from(`${JSON.stringify(journal, null, 2)}\n`);

function decodeJournal(text: string): Journal {
  const { version, files } = JSON.parse(text) as Journal;
  if (typeof version !== "string") throw new Error("not a journal");
  for (const entry of files) {
    if (entry.target !== undefined) parseTarget(entry.target);
    if (![entry.path, entry.temp, entry.after].every((value) => typeof value === "string")) throw new Error("not a journal");
    // These files get deleted, so be sure that they are ours.
    if (!stagedName.test(entry.temp.split("/").at(-1)!)) throw new Error("not a journal");
  }
  return { version, files };
}

/** The change that makes a file in `.kui` have this content, or null when it already has it. */
function recordChange(projectRoot: string, path: string, content: Buffer): FileChange | null {
  const { physicalPath, existing } = inspectDestination(projectRoot, path.split("/"));
  return existing?.equals(content) ? null : { displayPath: path, physicalPath, before: existing, content };
}

/** What has to be written so that `.kui` says this about these items. */
export function recordChanges(projectRoot: string, items: Map<string, ItemRecord>, originals?: ReadonlyMap<string, Buffer>): FileChange[] {
  return [...items].flatMap(([item, record]) => {
    if (record.files.size === 0) return [];
    const content = encodeRecord(record);
    // Only skip a read for a byte-for-byte match. Recheck the destination for every potential write.
    if (originals?.get(item)?.equals(content)) return [];
    return recordChange(projectRoot, recordPath(item), content) ?? [];
  });
}

/** Keeps the file with the theme as it is installed now, if `theme` is what the records are about to say. */
export function themeOriginalChange(projectRoot: string, record: ItemRecord | undefined, theme: RegistryItem | undefined, chosen: boolean): FileChange[] {
  const text = theme?.files.find(({ target }) => target === themeTarget)?.content.replaceAll("\r\n", "\n");
  if (text === undefined || record?.files.get(themeTarget) !== sha256(text)) return [];
  // The theme of the registry is in its history. A file from an earlier theme would only be confusing.
  if (!chosen && !existsSync(join(projectRoot, themeOriginalPath))) return [];
  return [recordChange(projectRoot, themeOriginalPath, Buffer.from(text)) ?? []].flat();
}

/** Tidies up after an update that was killed: what got there goes into the records, and what did not is removed. */
export function finishJournal(projectRoot: string, records: Records): void {
  if (records.unfinished) finish(projectRoot, records, records.unfinished);
  // Killed before there was a journal.
  const root = join(projectRoot, recordDirectory);
  for (const name of existsSync(root) ? readdirSync(root) : []) if (stagedName.test(name)) removeStaged(projectRoot, `${recordDirectory}/${name}`);
}

function finish(projectRoot: string, records: Records, unfinished: Journal): void {
  const touched = new Set(unfinished.files.flatMap(({ item }) => item ?? []));
  commitChanges(recordChanges(projectRoot, new Map([...records.items].filter(([name]) => touched.has(name)))), "Update");
  for (const { temp } of unfinished.files) removeStaged(projectRoot, temp);
  rmSync(inspectDestination(projectRoot, journalPath.split("/")).physicalPath, { force: true });
  records.unfinished = null;
}

function removeStaged(projectRoot: string, path: string): void {
  try {
    const { physicalPath, existing } = inspectDestination(projectRoot, path.split("/"));
    if (existing) unlinkSync(physicalPath);
  } catch {
    // Not worth stopping for.
  }
}

/** Writes files that people may have edited, with a journal for the case that this is killed halfway. */
export function commitWithJournal(projectRoot: string, version: string, changes: (FileChange & { temp: string })[], installed: Map<FileChange, Required<Pick<JournalEntry, "item" | "target" | "installed">>>): void {
  const files = changes.map((change): JournalEntry => ({
    path: change.displayPath,
    temp: [...change.displayPath.split("/").slice(0, -1), change.temp].join("/"),
    after: sha256(change.content),
    ...installed.get(change),
  }));
  const journal = recordChange(projectRoot, journalPath, encodeJournal({ version, files }))!;
  commitChanges([journal], "Update");
  try {
    commitChanges(changes, "Update");
  } finally {
    // Also after a failure, because everything was put back.
    rmSync(journal.physicalPath, { force: true });
    try {
      rmdirSync(dirname(journal.physicalPath));
    } catch {
      // There are records in it.
    }
  }
}
