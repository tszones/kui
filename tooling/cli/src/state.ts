import { readdirSync } from "node:fs";
import { basename, join } from "node:path";
import type { KuiConfig } from "./config";
import { desktopSourceDir } from "./desktop";
import type { GradleModule } from "./gradle";
import { destinationOf } from "./install";
import { hasConflictMarkers, similarity } from "./merge";
import { type Destination, inspectDestination, parseConfigDir } from "./paths";
import type { Records } from "./record";
import {
  type FileVersion,
  limits,
  loadHistory,
  loadIconIndex,
  loadItem,
  loadVersion,
  type RegistryHistory,
  type RegistryItem,
  type RegistrySource,
} from "./registry";
import { originalOf, type PackageMapping, rewritePackage } from "./rewrite";
import { readSource, sha256, type SourceText } from "./text";
import { themeTarget } from "./theme";

/**
 * - `same`: what the registry has now.
 * - `changed`: edited in the project, with no newer version.
 * - `update`: as it was installed, and there is a newer version.
 * - `both`: edited, and there is a newer version.
 * - `new`: the item has this file now and did not when it was installed.
 * - `missing`: it was installed and is no longer there.
 * - `conflict`: an earlier merge left markers in it.
 * - `removed`: the item no longer has this file.
 * - `unknown`: nothing says which version it was made from.
 */
export type FileStatus = "same" | "changed" | "update" | "both" | "new" | "missing" | "conflict" | "removed" | "unknown";

export type FileState = {
  item: string;
  target: string;
  displayPath: string;
  physicalPath: string;
  status: FileStatus;
  /** Whether it differs from every version of the registry. */
  edited: boolean;
  existing: Buffer | null;
  source: SourceText | null;
  /** What was installed, with the package of the project. Null when it is not known. */
  base: string | null;
  installed: string | null;
  /** What the registry has now, with the package of the project. Null when it no longer has the file. */
  latest: { sha256: string; text: string } | null;
  /** Where the project has a file like this one, when it is not at its place. */
  movedTo?: string;
  /** Why nothing can be said about it. */
  reason?: string;
};

export type ItemState = {
  name: string;
  /** Null when the registry no longer has it. */
  item: RegistryItem | null;
  /** The new name of an item that is gone. */
  renamed?: string;
  recorded: boolean;
  files: FileState[];
  /** Titles of what changed since it was installed, oldest first. */
  changes: FileVersion[];
};

export type Workspace = {
  projectRoot: string;
  config: KuiConfig;
  mapping: PackageMapping | null;
  source: RegistrySource;
  records: Records;
  /** The module that `sourceDir` is in, if it was found. */
  module: GradleModule | null;
};

/** Below this, a file has more of its own than of the version it is compared with. */
const alike = 0.5;
const parallelRequests = 8;

export async function mapLimit<T, R>(values: T[], action: (value: T) => Promise<R>): Promise<R[]> {
  const results = new Array<R>(values.length);
  let next = 0;
  const work = async () => {
    while (next < values.length) {
      const at = next++;
      results[at] = await action(values[at]!);
    }
  };
  await Promise.all(Array.from({ length: Math.min(parallelRequests, values.length) }, work));
  return results;
}

/** Everything that was installed: what the records say, and what has files without a record. */
export function installedNames(workspace: Workspace): string[] {
  const { source, records } = workspace;
  const found = source.index.items
    .filter((item) => {
      try {
        return item.files.some(({ target }) => locate(workspace, item.name, target).existing !== null);
      } catch (error) {
        // Without a desktop target there is no place for it, so it cannot be there.
        if (item.sourceSet === "desktop") return false;
        throw error;
      }
    })
    .map(({ name }) => name);
  return [...new Set([...records.items.keys(), ...records.damaged.keys(), ...found])].sort();
}

/** Where the files of an item go when it only exists for the desktop. Otherwise undefined. */
export function desktopDirOf({ config, module, source }: Workspace, name: string): string | undefined {
  const item = source.index.items.find((listed) => listed.name === name);
  return item?.sourceSet === "desktop" ? desktopSourceDir(config, module, [item]) : undefined;
}

function locate(workspace: Workspace, item: string, target: string): Destination & { displayPath: string } {
  const { projectRoot, config } = workspace;
  const segments = destinationOf(config, target, desktopDirOf(workspace, item));
  return { ...inspectDestination(projectRoot, segments), displayPath: segments.join("/") };
}

/** `names` and everything they need now, dependencies first. */
export function withDependencies(source: RegistrySource, names: string[]): string[] {
  const listed = new Map(source.index.items.map((item) => [item.name, item]));
  const order = new Set<string>();
  const visit = (name: string, trail: Set<string>) => {
    if (order.has(name) || trail.has(name)) return;
    const dependencies = listed.get(name)?.registryDependencies ?? (name.startsWith("icon/") && listed.has("icon") ? ["icon"] : []);
    for (const dependency of dependencies) visit(dependency, new Set([...trail, name]));
    order.add(name);
  };
  for (const name of names) visit(name, new Set());
  return [...order];
}

/** Compares every file of `names` with what was installed and with what the registry has now. */
export async function inspectItems(workspace: Workspace, names: string[]): Promise<ItemState[]> {
  const { source, records } = workspace;
  const listed = new Map(source.index.items.map((item) => [item.name, item]));
  const icons = names.some((name) => name.startsWith("icon/")) && source.index.icons ? await loadIconIndex(source) : null;
  const items = await mapLimit(names, async (name) => {
    const icon = name.startsWith("icon/") ? name.slice("icon/".length) : null;
    const exists = icon === null ? listed.has(name) : icons?.icons.has(icon);
    return exists ? loadItem(source, name, listed.get(name)) : null;
  });
  const bytes = items.flatMap((item) => item?.files ?? []).reduce((sum, { content }) => sum + Buffer.byteLength(content), 0);
  if (bytes > limits.installBytes) throw new Error(`Refusing to compare more than ${limits.installBytes} bytes at once.`);
  const versions = new Versions(workspace, items.flatMap((item) => item?.files.flatMap(({ original }) => original ?? []) ?? []));
  const moved = new MovedFiles(workspace);
  // A file can go from one item to another. It is only gone when no item has it.
  const recorded = new Map([...records.items.values()].flatMap(({ files }) => [...files]));
  const owners = new Set(source.index.items.flatMap((item) => item.files.map(({ target }) => target)));

  return Promise.all(names.map(async (name, index): Promise<ItemState> => {
    const item = items[index]!;
    const record = records.items.get(name);
    const latest = new Map(item?.files.map(({ target, content }) => [target, content.replaceAll("\r\n", "\n")]));
    const targets = new Set([...latest.keys(), ...(record?.files.keys() ?? []), ...(item && !record ? await versions.targetsOf(name) : [])]);
    const files: FileState[] = [];
    for (const target of targets) {
      const content = latest.get(target);
      if (content === undefined && owners.has(target)) continue;
      const file = await inspectFile(workspace, versions, moved, name, target, content, record?.files.get(target) ?? recorded.get(target));
      if (file) files.push(file);
    }
    const alias = name.startsWith("icon/") ? icons?.aliases.get(name.slice("icon/".length)) : undefined;
    return {
      name,
      item,
      ...(!item && alias ? { renamed: `icon/${alias}` } : {}),
      recorded: record !== undefined,
      files,
      changes: await versions.changesOf(files),
    };
  }));
}

async function inspectFile(
  workspace: Workspace,
  versions: Versions,
  moved: MovedFiles,
  item: string,
  target: string,
  content: string | undefined,
  recorded: string | undefined,
): Promise<FileState | null> {
  const { mapping } = workspace;
  const { displayPath, physicalPath, existing } = locate(workspace, item, target);
  const latest = content === undefined ? null : { sha256: sha256(content), text: mapping ? rewritePackage(content, mapping, target) : content };
  const source = existing && readSource(existing);
  const state = (status: FileStatus, more: Partial<FileState> = {}): FileState => ({
    item, target, displayPath, physicalPath, existing, source, latest,
    status, edited: false, base: null, installed: recorded ?? null, ...more,
  });

  if (!existing) {
    // Without a record, a file that was removed looks like one that has never been there.
    if (!latest) return null;
    const movedTo = moved.find(displayPath, latest.text);
    const place = movedTo ? { movedTo } : {};
    if (!recorded) return state(movedTo ? "missing" : "new", place);
    return state("missing", { ...place, base: recorded === latest.sha256 ? latest.text : await versions.textOf(recorded, target) });
  }
  if (!source) return state("unknown", { edited: true, reason: "it is not UTF-8 text" });
  if (hasConflictMarkers(source.text)) return state("conflict", { edited: true });
  if (latest && source.text === latest.text) return state("same", { base: latest.text, installed: latest.sha256 });

  let installed = recorded;
  let base: string | null = null;
  if (!installed) {
    const found = await versions.closest(target, source.text);
    if (typeof found === "string") return latest && state("unknown", { edited: true, reason: found });
    ({ sha256: installed, text: base } = found);
  }
  const exact = originalOf(source.text, mapping, target);
  let intact = exact === installed;
  if (!intact && recorded && base === null && (await versions.has(target, exact))) {
    // Somebody went back to an earlier version, and not in the record.
    [installed, intact] = [exact, true];
  }
  // With a theme that the project chose, the registry never had this file.
  if (recorded && intact && latest && target !== themeTarget && installed !== latest.sha256 && (await versions.has(target, installed)) === false) {
    return state("unknown", { installed, reason: "this registry has never had the version that was installed. Was it another one? Then add --registry" });
  }
  base ??= intact ? source.text : installed === latest?.sha256 ? latest.text : await versions.textOf(installed, target);
  const edited = !intact && base !== source.text;
  const status = !latest ? "removed" : installed === latest.sha256 ? "changed" : edited ? "both" : "update";
  return state(status, { edited: edited || status === "changed", base, installed });
}

/** The earlier contents of files. Each is loaded once, and only when something needs it. */
class Versions {
  private history: Promise<RegistryHistory | null> | undefined;
  private readonly texts = new Map<string, Promise<string | null>>();
  private readonly known: Map<string, string>;

  /** @param known contents that are at hand already. */
  constructor(private readonly workspace: Workspace, known: string[]) {
    this.known = new Map(known.map((text) => [sha256(text), text]));
  }

  private load(): Promise<RegistryHistory | null> {
    return (this.history ??= loadHistory(this.workspace.source));
  }

  textOf(digest: string, target: string): Promise<string | null> {
    const { source, mapping, records } = this.workspace;
    const known = this.known.get(digest) ?? (records.themeOriginal?.sha256 === digest ? records.themeOriginal.text : undefined);
    if (known !== undefined) return Promise.resolve(mapping ? rewritePackage(known, mapping, target) : known);
    let text = this.texts.get(digest);
    if (!text) {
      text = loadVersion(source, digest).then((content) => (content !== null && mapping ? rewritePackage(content, mapping, target) : content));
      this.texts.set(digest, text);
    }
    return text;
  }

  /** Every file that an item has ever had. */
  async targetsOf(item: string): Promise<string[]> {
    return [...((await this.load())?.get(item)?.keys() ?? [])];
  }

  /** The versions of a file, also from when it belonged to another item. */
  private async versionsOf(target: string): Promise<FileVersion[]> {
    const history = await this.load();
    return [...(history?.values() ?? [])].flatMap((files) => files.get(target) ?? []);
  }

  /** Whether a file has ever been like this. Undefined when the registry does not say, as for icons. */
  async has(target: string, digest: string): Promise<boolean | undefined> {
    const versions = await this.versionsOf(target);
    return versions.length > 0 ? versions.some((version) => version.sha256 === digest) : undefined;
  }

  /** The version that a file without a record was made from, or why there is none. */
  async closest(target: string, text: string): Promise<{ sha256: string; text: string } | string> {
    if (!(await this.load())) return "it differs from the version in this registry, which has no older ones to compare";
    const versions = await this.versionsOf(target);
    const { mapping } = this.workspace;
    const digest = originalOf(text, mapping, target);
    if (versions.some((version) => version.sha256 === digest)) return { sha256: digest, text };
    const texts = await mapLimit(versions, (version) => this.textOf(version.sha256, target));
    let best = -1;
    let score = alike;
    // Of two that are equally close, the older one is safe: at worst, a merge asks about something that was there already.
    for (const [index, candidate] of texts.entries()) {
      const likeness = candidate === null ? 0 : similarity(candidate, text);
      if (likeness > score) [best, score] = [index, likeness];
    }
    if (best < 0) return "it does not look like any version of this file";
    return { sha256: versions[best]!.sha256, text: texts[best]! };
  }

  async changesOf(files: FileState[]): Promise<FileVersion[]> {
    const outdated = files.filter(({ status, installed, latest }) => latest && installed && installed !== latest.sha256 && status !== "same");
    if (outdated.length === 0) return [];
    // Only for people to read, so an update works without it.
    const history = await this.load().catch(() => null);
    if (!history) return [];
    const changes = new Map<string, FileVersion>();
    for (const { target, installed } of outdated) {
      const versions = await this.versionsOf(target);
      const from = versions.findIndex(({ sha256 }) => sha256 === installed);
      if (from < 0) continue;
      for (const version of versions.slice(from + 1)) if (version.change) changes.set(`${version.date} ${version.change}`, version);
    }
    return [...changes.values()].sort((one, other) => (one.date ?? "").localeCompare(other.date ?? ""));
  }
}

/** Looks for files that are no longer where they were installed. */
class MovedFiles {
  private files: Map<string, string[]> | undefined;

  constructor(private readonly workspace: Workspace) {}

  find(displayPath: string, text: string): string | undefined {
    const { projectRoot } = this.workspace;
    this.files ??= this.search();
    return this.files.get(basename(displayPath))?.find((path) => {
      const { existing } = inspectDestination(projectRoot, path.split("/"));
      const source = existing && readSource(existing);
      if (!source) return false;
      // An IDE changes the package of a file that it moves.
      const body = (code: string) => code.replace(/^(package|import) .*\n/gm, "");
      return similarity(body(source.text), body(text)) > alike;
    });
  }

  private search(): Map<string, string[]> {
    const found = new Map<string, string[]>();
    let left = 50_000;
    const visit = (segments: string[], depth: number) => {
      let entries;
      try {
        entries = readdirSync(join(this.workspace.projectRoot, ...segments), { withFileTypes: true });
      } catch {
        return;
      }
      for (const entry of entries) {
        if ((left -= 1) < 0) return;
        if (entry.isDirectory()) {
          if (depth < 40 && !/^(\..*|build|node_modules)$/.test(entry.name)) visit([...segments, entry.name], depth + 1);
        } else if (entry.isFile() && entry.name.endsWith(".kt")) {
          found.set(entry.name, [...(found.get(entry.name) ?? []), [...segments, entry.name].join("/")]);
        }
      }
    };
    visit([], 0);
    return found;
  }
}

export const sourceDirectory = (config: KuiConfig) => parseConfigDir(config.sourceDir, "sourceDir").join("/");
