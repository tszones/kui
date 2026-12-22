import { execFile } from "node:child_process";
import { mkdtemp, readFile, rm, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import { promisify } from "node:util";

const run = promisify(execFile);
const REGISTRY_URL = "https://kui.tszones.com/r";

export type CliRun = { item: string; add: string[]; edited: string; again: string[] };

/**
 * Runs the real CLI in a temporary project: `add card`, then an edit to one file, then `add card` again.
 * The home page prints this output, so it cannot drift from the CLI.
 */
export async function runCli(repoRoot: string): Promise<CliRun> {
  const registry = resolve(repoRoot, "registry");
  const cli = resolve(repoRoot, "tooling/cli/src/index.ts");
  const project = await mkdtemp(join(tmpdir(), "kui-site-"));
  const kui = async (...args: string[]) => {
    const { KUI_REGISTRY: _, ...env } = process.env;
    const { stdout } = await run("bun", [cli, ...args], { cwd: project, env }).catch((error: { code?: unknown; stdout?: string }) => {
      // A conflict exits with 1 and still prints the report.
      if (error.code === 1 && error.stdout?.includes("Done:")) return { stdout: error.stdout };
      throw error;
    });
    // People who install from npm read the registry from the site.
    return stdout.replaceAll(registry, REGISTRY_URL).trimEnd().split("\n");
  };
  try {
    await kui("init", "--package", "com.example.app");
    const add = await kui("add", "card");
    const edited = add.find((line) => line.includes("/KuiRadius.kt"))?.trim().split(/\s+/)[1];
    if (!edited) throw new Error("`kui add card` no longer writes KuiRadius.kt; update vite-plugins/cli-run.ts");
    const path = join(project, edited);
    const source = await readFile(path, "utf8");
    const changed = source.replace(/(val lg: Dp = )\d+/, (_, before: string) => `${before}20`);
    if (changed === source) throw new Error("KuiRadius.kt has no lg value to edit; update vite-plugins/cli-run.ts");
    await writeFile(path, changed);
    const again = await kui("add", "card");
    return { item: "card", add, edited, again };
  } finally {
    await rm(project, { recursive: true, force: true });
  }
}
