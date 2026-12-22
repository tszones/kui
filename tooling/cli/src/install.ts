import { randomUUID } from "node:crypto";
import {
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
import { inspectDestination, parentIsUnchanged, parseConfigDir, parseTarget } from "./paths";
import type { RegistryItem } from "./registry";
import { type PackageMapping, rewritePackage } from "./rewrite";

export type InstallEntry = {
  item: string;
  /** Final bytes, after any package rewrite. */
  content: Buffer;
  /** Project-relative path with forward slashes, for display. */
  displayPath: string;
  physicalPath: string;
  status: "write" | "skip" | "conflict";
};

/** Decides what would happen to every file. Never writes. */
export function planInstall(
  projectRoot: string,
  config: KuiConfig,
  mapping: PackageMapping | null,
  items: RegistryItem[],
): InstallEntry[] {
  const sourceDir = parseConfigDir(config.sourceDir, "sourceDir");
  const roots = {
    theme: parseConfigDir(config.themeDir, "themeDir"),
    components: parseConfigDir(config.componentsDir, "componentsDir"),
  };
  const owners = new Map<string, string>();
  const entries: InstallEntry[] = [];

  for (const item of items) {
    for (const file of item.files) {
      const target = parseTarget(file.target);
      const segments = [...sourceDir, ...roots[target.root], ...target.rest];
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
      const status = existing === null ? "write" : isUnchanged(existing, content) ? "skip" : "conflict";
      entries.push({ item: item.name, content, displayPath, physicalPath, status });
    }
  }
  return entries;
}

/** Line endings do not count: Git for Windows checks files out with CRLF by default. */
function isUnchanged(existing: Buffer, content: Buffer): boolean {
  if (existing.equals(content)) return true;
  // latin1 keeps every byte apart, so files that are not UTF-8 cannot look equal.
  const lf = (bytes: Buffer) => bytes.toString("latin1").replaceAll("\r\n", "\n");
  return lf(existing) === lf(content);
}

/**
 * Writes all planned files or none. Every file is staged next to its target
 * first and only then renamed into place; a failure undoes the whole run.
 */
export function commitInstall(entries: InstallEntry[]): void {
  const pending = entries.filter((entry) => entry.status === "write");
  const createdDirs: string[] = [];
  const staged: { entry: InstallEntry; temp: string }[] = [];
  const installed: InstallEntry[] = [];

  try {
    for (const entry of pending) {
      ensureDirectory(dirname(entry.physicalPath), createdDirs);
      if (!parentIsUnchanged(entry.physicalPath)) {
        throw new Error(`${entry.displayPath}: its directory changed during the install`);
      }
      const temp = join(dirname(entry.physicalPath), `.kui-${randomUUID()}.tmp`);
      staged.push({ entry, temp });
      writeFileSync(temp, entry.content, { flag: "wx" });
    }
    for (const { entry, temp } of staged) {
      if (
        !parentIsUnchanged(entry.physicalPath) ||
        lstatSync(entry.physicalPath, { throwIfNoEntry: false })
      ) {
        throw new Error(`${entry.displayPath}: the path changed during the install`);
      }
      renameSync(temp, entry.physicalPath);
      installed.push(entry);
    }
  } catch (error) {
    const leftovers = rollBack(staged.map(({ temp }) => temp), installed, createdDirs);
    const reason = (error as Error).message;
    throw new Error(
      leftovers.length === 0
        ? `Install failed, no files were changed: ${reason}`
        : `Install failed: ${reason}\nThese files could not be cleaned up:\n` +
          leftovers.map((path) => `  ${path}`).join("\n"),
    );
  }
}

function ensureDirectory(path: string, created: string[]): void {
  if (lstatSync(path, { throwIfNoEntry: false })) return;
  ensureDirectory(dirname(path), created);
  mkdirSync(path);
  created.push(path);
}

function rollBack(temps: string[], installed: InstallEntry[], createdDirs: string[]): string[] {
  const leftovers: string[] = [];
  const remove = (path: string, expected?: Buffer) => {
    try {
      // Only remove what this run wrote, never something saved over it since.
      if (expected && !readFileSync(path).equals(expected)) leftovers.push(path);
      else unlinkSync(path);
    } catch (error) {
      // ENOTDIR: a parent is a file by now, so there is nothing at this path either.
      if (!["ENOENT", "ENOTDIR"].includes((error as NodeJS.ErrnoException).code ?? "")) leftovers.push(path);
    }
  };
  for (const temp of temps) remove(temp);
  for (const entry of installed) remove(entry.physicalPath, entry.content);
  for (const directory of createdDirs.reverse()) {
    try {
      rmdirSync(directory);
    } catch {
      // Not empty: something else uses it now.
    }
  }
  return leftovers;
}
