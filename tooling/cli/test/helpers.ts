import { lstatSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from "node:fs";
import { join, resolve } from "node:path";

export const cliPath = resolve(import.meta.dir, "../src/index.ts");
export const repoRoot = resolve(import.meta.dir, "../../..");
export const sourceDir = "src/commonMain/kotlin";

export async function kui(
  args: string[],
  cwd: string,
  options: { runtime?: string; script?: string; env?: Record<string, string> } = {},
) {
  const { KUI_REGISTRY: _ignored, ...env } = process.env;
  const proc = Bun.spawn([options.runtime ?? "bun", options.script ?? cliPath, ...args], {
    cwd,
    env: { ...env, ...options.env },
    stdout: "pipe",
    stderr: "pipe",
  });
  const [stdout, stderr, exitCode] = await Promise.all([
    new Response(proc.stdout).text(),
    new Response(proc.stderr).text(),
    proc.exited,
  ]);
  return { exitCode, stdout, stderr };
}

export function makeProject(dir: string, config: Record<string, unknown> = {}): string {
  mkdirSync(dir, { recursive: true });
  writeFileSync(
    join(dir, "kui.json"),
    JSON.stringify({
      style: "neutral",
      platform: "multiplatform",
      sourceDir,
      componentsDir: "ui/components",
      themeDir: "ui/theme",
      ...config,
    }),
  );
  return dir;
}

export type FixtureItem = Record<string, unknown> & { name: string };

export function item(
  name: string,
  files: Record<string, unknown> = { [`ui/components/${name}/${name}.kt`]: `val ${name} = 1\n` },
  extra: Record<string, unknown> = {},
): FixtureItem {
  return {
    name,
    title: name,
    description: name,
    type: "registry:ui",
    dependencies: [],
    registryDependencies: [],
    files: Object.entries(files).map(([target, content]) => ({ path: target, target, content })),
    ...extra,
  };
}

/** Writes a built-artifact directory without going through registry:build's own checks. */
export function writeArtifacts(dir: string, items: FixtureItem[], index: Record<string, unknown> = {}) {
  mkdirSync(dir, { recursive: true });
  writeFileSync(
    join(dir, "index.json"),
    JSON.stringify({ schemaVersion: 1, name: "fixture", version: "1", items, ...index }),
  );
  for (const entry of items) writeFileSync(join(dir, `${entry.name}.json`), JSON.stringify(entry));
  return dir;
}

/** Every path below `dir` with file contents and link targets, to prove nothing changed. */
export function snapshot(dir: string): Record<string, string> {
  const result: Record<string, string> = {};
  for (const name of readdirSync(dir, { recursive: true }) as string[]) {
    const stats = lstatSync(join(dir, name));
    result[name] = stats.isFile()
      ? readFileSync(join(dir, name), "utf8")
      : stats.isDirectory()
        ? "<dir>"
        : "<link>";
  }
  return result;
}
