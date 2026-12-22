import { relative, sep } from "node:path";
import { version } from "../package.json";

/**
 * The words that start this CLI again the way the user started it, so that
 * every command it prints can be pasted. `script` is argv[1].
 */
export function detectRunner(
  script: string,
  env: Record<string, string | undefined>,
  cwd: string,
  isRepoSource: boolean,
): string {
  if (isRepoSource) return `bun ${quote(script)}`;
  const path = script.replaceAll("\\", "/");
  const agent = env.npm_config_user_agent?.split("/")[0];

  // One-off runs live in a cache directory of the package manager.
  if (path.includes("/_npx/")) return "npx kui-kt@latest";
  if (/\/\.?bunx-/.test(path)) return "bunx kui-kt@latest";
  // pnpm and Yarn pass over versions that are less than a day old, so for them "@latest" can be an older version than this
  // one. This one they have just accepted.
  if (/\/dlx(-[^/]*)?\//.test(path)) return `${agent === "yarn" ? "yarn" : "pnpm"} dlx kui-kt@${version}`;
  if (/\/xfs-[^/]*\//.test(path)) return `yarn dlx kui-kt@${version}`;

  // A dev dependency of this directory or one above it.
  const modules = path.indexOf("/node_modules/");
  if (modules >= 0) {
    const fromOwner = relative(script.slice(0, modules) || sep, cwd);
    if (!fromOwner.startsWith("..") && !/^[A-Za-z]:/.test(fromOwner)) {
      if (agent === "bun") return "bunx kui";
      if (agent === "pnpm") return "pnpm exec kui";
      if (agent === "yarn") return "yarn kui";
      return "npx kui";
    }
  }
  return "kui";
}

/**
 * Quotes an argument for POSIX shells, PowerShell, and cmd alike, when it needs
 * it. A Windows path does: Git Bash drops backslashes outside quotes.
 */
export function quote(value: string): string {
  if (/^[\p{L}\p{N}_@%+=:,./-]+$/u.test(value)) return value;
  return `"${value.replace(/(["$`])/g, "\\$1")}"`;
}
