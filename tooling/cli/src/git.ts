import { spawnSync } from "node:child_process";

/**
 * The files below `directories` with changes that are not committed, also when git ignores them, relative to the project.
 * Null without git, and when the project is not in a repository. Kui does not need either.
 */
export function uncommittedFiles(projectRoot: string, directories: string[]): Set<string> | null {
  const git = (...args: string[]) => {
    const result = spawnSync("git", ["--no-optional-locks", "-c", "core.fsmonitor=false", ...args], { cwd: projectRoot, encoding: "utf8", timeout: 10_000, maxBuffer: 64 * 1024 * 1024 });
    return result.status === 0 ? result.stdout : null;
  };
  const prefix = git("rev-parse", "--show-prefix")?.trim();
  if (prefix === undefined) return null;
  const status = git("--literal-pathspecs", "status", "--porcelain=v1", "-z", "--untracked-files=all", "--ignored", "--no-renames", "--", ...directories.map((directory) => directory || "."));
  if (status === null) return null;
  // Paths are relative to the repository: "XY path".
  return new Set(status.split("\0").filter(Boolean).map((entry) => entry.slice(3 + prefix.length)));
}
