import { execFile } from "node:child_process";
import { mkdir, mkdtemp, readFile, rm, writeFile } from "node:fs/promises";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { promisify } from "node:util";

const run = promisify(execFile);
const REGISTRY_URL = "https://kui.tszones.com/r";

export type CliRun = { item: string; sourceDir: string; add: string[]; edited: string; again: string[] };

/** The parts of a new multiplatform project that the CLI looks at. */
const project = {
  "settings.gradle.kts": 'include(":shared")\n',
  "shared/build.gradle.kts": `plugins {
    kotlin("multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(compose.foundation)
        }
    }
}
`,
  "shared/src/commonMain/kotlin/com/example/app/App.kt": "package com.example.app\n",
};

/**
 * Runs the real CLI in a temporary project: `add card`, then an edit to one file, then `add card` again.
 * The home page prints this output, so it cannot drift from the CLI.
 */
export async function runCli(repoRoot: string): Promise<CliRun> {
  const registry = resolve(repoRoot, "registry");
  const cli = resolve(repoRoot, "tooling/cli/src/index.ts");
  const root = await mkdtemp(join(tmpdir(), "kui-site-"));
  const kui = async (...args: string[]) => {
    const { KUI_REGISTRY: _, ...env } = process.env;
    const { stdout } = await run("bun", [cli, ...args], { cwd: root, env }).catch((error: { code?: unknown; stdout?: string }) => {
      // A conflict exits with 1 and still prints the report.
      if (error.code === 1 && error.stdout?.includes("Done:")) return { stdout: error.stdout };
      throw error;
    });
    // People who install from npm read the registry from the site.
    return stdout.replaceAll(registry, REGISTRY_URL).trimEnd().split("\n");
  };
  try {
    for (const [path, content] of Object.entries(project)) {
      await mkdir(dirname(join(root, path)), { recursive: true });
      await writeFile(join(root, path), content);
    }
    const add = await kui("add", "card");
    const { sourceDir } = JSON.parse(await readFile(join(root, "kui.json"), "utf8")) as { sourceDir: string };
    const edited = add.find((line) => line.includes("/KuiRadius.kt"))?.trim().split(/\s+/)[1];
    if (!edited) throw new Error("`kui add card` no longer writes KuiRadius.kt; update vite-plugins/cli-run.ts");
    const path = join(root, sourceDir, edited);
    const source = await readFile(path, "utf8");
    const changed = source.replace(/(val lg: Dp = )\d+/, (_, before: string) => `${before}20`);
    if (changed === source) throw new Error("KuiRadius.kt has no lg value to edit; update vite-plugins/cli-run.ts");
    await writeFile(path, changed);
    const again = await kui("add", "card");
    return { item: "card", sourceDir, add, edited, again };
  } finally {
    await rm(root, { recursive: true, force: true });
  }
}
