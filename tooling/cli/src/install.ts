import { randomUUID } from "node:crypto";
import {
  chmodSync,
  lstatSync,
  mkdirSync,
  readFileSync,
  renameSync,
  rmdirSync,
  unlinkSync,
  writeFileSync,
} from "node:fs";
import { dirname, join } from "node:path";
import type { KuiConfig } from "./config";
import { hasConflictMarkers } from "./merge";
import { inspectDestination, parentIsUnchanged, parseConfigDir, parseTarget, screensDirOf } from "./paths";
import type { RegistryItem } from "./registry";
import { originalOf, type PackageMapping, rewritePackage } from "./rewrite";
import { readSource, sha256 } from "./text";

export type InstallEntry = {
  item: string;
  /** Path in the registry, such as `ui/components/card/KuiCard.kt`. */
  target: string;
  /** SHA-256 of the file in the registry, which `kui update` looks up. */
  sha256: string;
  /** The same without the theme of the project. */
  themeless: string;
  /** Final bytes, after any package rewrite. */
  content: Buffer;
  /** Project-relative path with forward slashes, for display. */
  displayPath: string;
  physicalPath: string;
  existing: Buffer | null;
  /**
   * `replace` is the file with the theme, as it was installed, when another theme was asked for.
   * `kept` is a file that the user edited and that has no newer version. `older` is one that is as it was installed and
   * has a newer version. Neither they nor a `conflict` are overwritten.
   */
  status: "write" | "replace" | "skip" | "kept" | "older" | "conflict";
};

/** Where the file of a registry goes, as segments below the project directory. */
export function destinationOf(config: KuiConfig, target: string, sourceDir = config.sourceDir): string[] {
  const { root, rest } = parseTarget(target);
  const directory = {
    theme: () => parseConfigDir(config.themeDir, "themeDir"),
    components: () => parseConfigDir(config.componentsDir, "componentsDir"),
    screens: () => parseConfigDir(screensDirOf(config), "screensDir"),
  }[root]();
  return [...parseConfigDir(sourceDir, "sourceDir"), ...directory, ...rest];
}

/** Decides what would happen to every file. Never writes. */
export function planInstall(
  projectRoot: string,
  config: KuiConfig,
  mapping: PackageMapping | null,
  items: RegistryItem[],
  /** Replaces `sourceDir` for items that only exist for the desktop. */
  desktopDir?: string,
  /** The version that a file was made from, if it is known. */
  installedAs: (item: string, target: string) => string | undefined = () => undefined,
  /** What the user asked for. An edited file in one of these is a conflict, also without a newer version. */
  requested: string[] = [],
): InstallEntry[] {
  const owners = new Map<string, string>();
  const entries: InstallEntry[] = [];

  for (const item of items) {
    for (const file of item.files) {
      const segments = destinationOf(config, file.target, item.sourceSet === "desktop" ? desktopDir : undefined);
      const displayPath = segments.join("/");
      const { physicalPath, existing } = inspectDestination(projectRoot, segments);

      // Compare case-insensitively: macOS and Windows would merge the files.
      const key = physicalPath.toLowerCase();
      const owner = owners.get(key);
      if (owner !== undefined) {
        throw new Error(
          `Registry items "${owner}" and "${item.name}" both install ${displayPath}.`,
        );
      }
      owners.set(key, item.name);

      const text = mapping ? rewritePackage(file.content, mapping, file.target) : file.content;
      const content = Buffer.from(text, "utf8");
      const version = sha256(file.content.replaceAll("\r\n", "\n"));
      const status =
        existing === null
          ? "write"
          : isUnchanged(existing, content)
            ? "skip"
            : statusOfOther(existing, text, mapping, file.target, version, installedAs(item.name, file.target), requested.includes(item.name));
      entries.push({ item: item.name, target: file.target, sha256: version, themeless: file.original === undefined ? version : sha256(file.original), content, displayPath, physicalPath, existing, status });
    }
  }
  return entries;
}

function statusOfOther(
  existing: Buffer,
  text: string,
  mapping: PackageMapping | null,
  target: string,
  version: string,
  installed: string | undefined,
  requested: boolean,
): "kept" | "older" | "conflict" {
  const source = readSource(existing);
  if (!installed || !source) return "conflict";
  if (installed !== version) return originalOf(source.text, mapping, target) === installed ? "older" : "conflict";
  return !requested && isEditOf(source.text, text) ? "kept" : "conflict";
}

/** Whether a file that was made from `text` can stay as it is: in the same package, and without an unfinished merge. */
function isEditOf(existing: string, text: string): boolean {
  const packageOf = (code: string) => code.match(/^package .*$/m)?.[0].trim();
  return !hasConflictMarkers(existing) && packageOf(existing) === packageOf(text);
}

/** Line endings do not count: Git for Windows checks files out with CRLF by default. */
function isUnchanged(existing: Buffer, content: Buffer): boolean {
  if (existing.equals(content)) return true;
  // latin1 keeps every byte apart, so files that are not UTF-8 cannot look equal.
  const lf = (bytes: Buffer) => bytes.toString("latin1").replaceAll("\r\n", "\n");
  return lf(existing) === lf(content);
}

/** Writes the planned files, and `others`, such as the record of what was installed. */
export function commitInstall(entries: InstallEntry[], others: FileChange[] = []): void {
  const changes = entries.filter(({ status }) => status === "write" || status === "replace").map((entry) => ({ ...entry, before: entry.existing }));
  commitChanges([...changes, ...others]);
}

/** A file to write. `before` is what it replaces, or null when nothing may be there. */
export type FileChange = {
  /** Project-relative path with forward slashes, for display. */
  displayPath: string;
  physicalPath: string;
  before: Buffer | null;
  content: Buffer;
  /** Name of the staged file, which is in the same directory. */
  temp?: string;
};

export const tempName = () => `.kui-${randomUUID()}.tmp`;

/**
 * Writes all files or none. Every file is staged next to its target first and only then renamed into place, so nobody
 * ever sees half a file. A failure undoes the whole run, and so does a file that is not what it was when the run was
 * planned.
 */
export function commitChanges(changes: FileChange[], action = "Install"): void {
  const createdDirs: string[] = [];
  const temps: { change: FileChange; temp: string }[] = [];
  const written: FileChange[] = [];

  try {
    for (const change of changes) {
      ensureDirectory(dirname(change.physicalPath), createdDirs);
      if (!parentIsUnchanged(change.physicalPath)) {
        throw new Error(`${change.displayPath}: its directory changed during the ${action.toLowerCase()}`);
      }
      const temp = join(dirname(change.physicalPath), change.temp ?? tempName());
      temps.push({ change, temp });
      const mode = change.before && lstatSync(change.physicalPath, { throwIfNoEntry: false })?.mode;
      writeFileSync(temp, change.content, { flag: "wx" });
      if (mode) chmodSync(temp, mode & 0o777);
    }
    for (const { change, temp } of temps) {
      if (!parentIsUnchanged(change.physicalPath) || !isStill(change.physicalPath, change.before)) {
        throw new Error(`${change.displayPath}: the path changed during the ${action.toLowerCase()}`);
      }
      renameSync(temp, change.physicalPath);
      written.push(change);
    }
  } catch (error) {
    const leftovers = rollBack(temps.map(({ temp }) => temp), written, createdDirs);
    const reason = (error as Error).message;
    throw new Error(
      leftovers.length === 0
        ? `${action} failed, no files were changed: ${reason}`
        : `${action} failed: ${reason}\nThese files could not be ${written.some(({ before }) => before) ? "restored" : "cleaned up"}:\n` +
          leftovers.map((path) => `  ${path}`).join("\n"),
    );
  }
}

function isStill(path: string, before: Buffer | null): boolean {
  const stats = lstatSync(path, { throwIfNoEntry: false });
  return before === null ? !stats : stats !== undefined && stats.isFile() && readFileSync(path).equals(before);
}

function ensureDirectory(path: string, created: string[]): void {
  if (lstatSync(path, { throwIfNoEntry: false })) return;
  ensureDirectory(dirname(path), created);
  mkdirSync(path);
  created.push(path);
}

function rollBack(temps: string[], written: FileChange[], createdDirs: string[]): string[] {
  const leftovers: string[] = [];
  const undo = (path: string, action: () => void) => {
    try {
      action();
    } catch (error) {
      // ENOTDIR: a parent is a file by now, so there is nothing at this path either.
      if (!["ENOENT", "ENOTDIR"].includes((error as NodeJS.ErrnoException).code ?? "")) leftovers.push(path);
    }
  };
  for (const temp of temps) undo(temp, () => unlinkSync(temp));
  for (const { physicalPath, before, content } of written) {
    undo(physicalPath, () => {
      // Only undo what this run wrote, never something saved over it since.
      if (!readFileSync(physicalPath).equals(content)) leftovers.push(physicalPath);
      else if (before === null) unlinkSync(physicalPath);
      else {
        const temp = join(dirname(physicalPath), tempName());
        writeFileSync(temp, before, { flag: "wx", mode: lstatSync(physicalPath).mode & 0o777 });
        renameSync(temp, physicalPath);
      }
    });
  }
  for (const directory of createdDirs.reverse()) {
    try {
      rmdirSync(directory);
    } catch {
      // Not empty: something else uses it now.
    }
  }
  return leftovers;
}
