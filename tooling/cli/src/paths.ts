import { lstatSync, readFileSync, realpathSync } from "node:fs";
import { dirname, isAbsolute, join, relative, sep } from "node:path";

/** Only Kotlin sources may be installed. Anything else in a registry is refused. */
export const allowedExtension = ".kt";

const windowsReservedName = /^(con|prn|aux|nul|com\d|lpt\d)(\.|$)/i;
const controlCharacter = /[\u0000-\u001f\u007f-\u009f]/;

export function hasControlCharacter(value: string): boolean {
  return controlCharacter.test(value);
}

export type LogicalTarget = {
  root: "theme" | "components" | "screens";
  /** Path segments below `ui/theme`, `ui/components`, or `ui/screens`. */
  rest: string[];
};

/**
 * Parses a registry `target` such as `ui/components/card/KuiCard.kt`.
 *
 * Targets come from the network, so this is an allowlist: forward slashes,
 * plain ASCII segments, a known root, and a `.kt` file name.
 */
export function parseTarget(target: string): LogicalTarget {
  const refuse = (reason: string): never => {
    throw new Error(`Refusing unsafe registry target ${JSON.stringify(target)}: ${reason}.`);
  };

  if (target.includes("\\")) refuse("backslashes are not allowed");
  if (target.startsWith("/") || /^[A-Za-z]:/.test(target)) refuse("absolute paths are not allowed");
  const segments = target.split("/");
  for (const segment of segments) {
    if (segment === "") refuse("empty path segments are not allowed");
    if (segment === "." || segment === "..") refuse(`"${segment}" segments are not allowed`);
    if (
      !/^[A-Za-z0-9_][A-Za-z0-9_.-]*$/.test(segment) ||
      segment.endsWith(".") ||
      windowsReservedName.test(segment)
    ) {
      refuse(`segment ${JSON.stringify(segment)} is not a portable file name`);
    }
  }
  const [prefix, root, ...rest] = segments;
  if (prefix !== "ui" || !["theme", "components", "screens"].includes(root) || rest.length === 0) {
    refuse("it must be below ui/theme/, ui/components/, or ui/screens/");
  }
  if (!rest[rest.length - 1].endsWith(allowedExtension)) {
    refuse(`only ${allowedExtension} files can be installed`);
  }
  return { root: root as LogicalTarget["root"], rest };
}

/**
 * Validates a directory from kui.json and returns its segments. The directory
 * must be project-relative; `.` segments and a trailing slash are dropped.
 */
export function parseConfigDir(value: string, key: string): string[] {
  const refuse = (reason: string): never => {
    throw new Error(`kui.json "${key}" is not usable (${JSON.stringify(value)}): ${reason}.`);
  };

  if (hasControlCharacter(value)) refuse("control characters are not allowed");
  if (value.includes("\\")) refuse('use "/" as the path separator');
  if (value.startsWith("/") || /^[A-Za-z]:/.test(value)) {
    refuse("it must be relative to the project directory");
  }
  const segments: string[] = [];
  for (const segment of value.replace(/\/$/, "").split("/")) {
    if (segment === ".") continue;
    if (segment === "") refuse("empty path segments are not allowed");
    if (segment === "..") refuse('".." is not allowed, it must stay inside the project directory');
    // Windows strips trailing dots and spaces and gives ":" a special meaning.
    if (/[. ]$/.test(segment) || segment.includes(":")) {
      refuse(`segment ${JSON.stringify(segment)} is not a portable directory name`);
    }
    segments.push(segment);
  }
  return segments;
}

/** Where screens go. A kui.json from before 0.7 does not say. */
export const screensDirOf = ({ screensDir = "ui/screens" }: { screensDir?: string }): string => screensDir;

export function isInside(parent: string, child: string): boolean {
  const rel = relative(parent, child);
  return rel !== "" && rel !== ".." && !rel.startsWith(`..${sep}`) && !isAbsolute(rel);
}

export type Destination = {
  /** Path with every existing symbolic link resolved; safe to write to. */
  physicalPath: string;
  /** Current content, or null when nothing exists at the path. */
  existing: Buffer | null;
};

/**
 * Resolves `segments` below `projectRoot` one component at a time. Symbolic
 * links are followed only while they stay inside the project, so neither a
 * linked directory nor a (possibly dangling) linked file can redirect a write.
 */
export function inspectDestination(projectRoot: string, segments: string[]): Destination {
  const root = realpathSync(projectRoot);
  const shown = segments.join("/");
  let current = root;

  for (const [index, segment] of segments.entries()) {
    const isLast = index === segments.length - 1;
    let next = join(current, segment);
    let stats = lstatSync(next, { throwIfNoEntry: false });
    if (!stats) {
      return { physicalPath: join(current, ...segments.slice(index)), existing: null };
    }
    if (stats.isSymbolicLink()) {
      let real: string;
      try {
        real = realpathSync(next);
      } catch {
        throw new Error(`Refusing to write ${shown}: ${next} is a broken symbolic link.`);
      }
      if (real !== root && !isInside(root, real)) {
        throw new Error(
          `Refusing to write ${shown}: ${next} is a symbolic link that leaves the project directory.`,
        );
      }
      next = real;
      stats = lstatSync(next);
    }
    if (isLast) {
      if (!stats.isFile()) {
        throw new Error(`Refusing to write ${shown}: the path exists and is not a regular file.`);
      }
      return { physicalPath: next, existing: readFileSync(next) };
    }
    if (!stats.isDirectory()) {
      throw new Error(`Refusing to write ${shown}: ${next} is not a directory.`);
    }
    current = next;
  }
  throw new Error("Refusing to write to an empty path.");
}

/** True when `path`'s parent is still the real directory it was planned to be. */
export function parentIsUnchanged(path: string): boolean {
  const parent = dirname(path);
  return realpathSync(parent) === parent;
}
