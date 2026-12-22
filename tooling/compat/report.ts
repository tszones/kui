#!/usr/bin/env bun
// Reads what a run of this build left behind, and compares it with `minCompose` in every item.json.
//
//   bun report.ts 1.8.0 --out results/1.8.0.json   after a run: save it, and fail when an item needs a newer Compose than it says
//                                                  with --strict, also when an item has no minCompose
//   bun report.ts --table results                  a Markdown table of the saved runs
//   bun report.ts --write results                  set minCompose from them; needs a run of every version

import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { isScreen, readSourceRegistry } from "../cli/src/registry";

type Row = { version: string; androidCompileSdk: string } & Record<string, string>;
type Item = { name: string; type: string; minCompose?: string; sourceSet?: string; registryDependencies: string[] };
type Result = { jvm: boolean; android: boolean; tests: number; failed: string[] };
/** A test that cannot pass on some versions because of Compose itself. `from` is included, `before` is not. */
type Difference = { test: string; from?: string; before: string; why: string };
type Run = { compose: string; kotlin: string; compileSdk: string; items: Record<string, Result> };

const projects = resolve(import.meta.dir, "build/projects");
const testSources = resolve(import.meta.dir, "../../core/ui/src/commonTest/kotlin/dev/kui");
const registryRoot = resolve(import.meta.dir, "../../registry");
const { composeVersions: rows, items } = readSourceRegistry(registryRoot) as { composeVersions: Row[]; items: Item[] };
/** Without single icons, which work with every version. */
const dependenciesOf = ({ registryDependencies }: Item) => items.filter(({ name }) => registryDependencies.includes(name));
const differences: Difference[] = JSON.parse(readFileSync(join(import.meta.dir, "differences.json"), "utf8"));
const desktopOnly = new Set(items.filter(({ sourceSet }) => sourceSet === "desktop").map(({ name }) => name));
const order = (version: string) => rows.findIndex((row) => row.version === version);
const newest = rows.at(-1)!.version;

function readRun(version: string): Run {
  const row = rows[order(version)];
  if (!row) throw new Error(`No Compose ${version} in composeVersions`);
  const results: Record<string, Result> = {};
  for (const name of [...items.map((item) => item.name), "together"]) {
    const jvm = join(projects, "jvm", name, "build");
    const reports = join(jvm, "test-results/test");
    const xml = existsSync(reports) ? readdirSync(reports).filter((file) => file.endsWith(".xml")) : [];
    const failed: string[] = [];
    let tests = 0;
    for (const file of xml) {
      const text = readFileSync(join(reports, file), "utf8");
      for (const [, attributes, body] of text.matchAll(/<testcase ([^>]*?)(?:\/>|>([\s\S]*?)<\/testcase>)/g)) {
        tests += 1;
        const read = (key: string) => attributes.match(new RegExp(`\\b${key}="([^"]*)"`))?.[1] ?? "?";
        if (!/<(?:failure|error)\b/.test(body ?? "")) continue;
        const message = body.match(/\bmessage="([^"]{0,300})/)?.[1].replaceAll(/&#10;|\n/g, " ") ?? "";
        failed.push(`${read("classname").split(".").at(-1)}.${read("name")}: ${message}`);
      }
    }
    // Tests that do not compile leave no report.
    const tested = name === "together" || existsSync(join(testSources, name === "theme" ? "theme" : `components/${name.replaceAll("-", "")}`));
    if (tested && tests === 0) failed.push("no test ran");
    results[name] = {
      jvm: existsSync(join(jvm, "compiled")),
      android: name === "together" || desktopOnly.has(name) || existsSync(join(projects, "android", name, "build/compiled")),
      tests,
      failed,
    };
  }
  return { compose: version, kotlin: row.kotlin, compileSdk: row.androidCompileSdk, items: results };
}

function known(compose: string, failure: string): Difference | undefined {
  const at = order(compose);
  return differences.find(
    ({ test, from, before }) =>
      failure.startsWith(`${test}:`) && at < order(before) && (from === undefined || at >= order(from)),
  );
}

const unexpected = ({ compose }: Run, { failed }: Result) => failed.filter((failure) => !known(compose, failure));

function works(run: Run, name: string): boolean {
  const result = run.items[name];
  return result !== undefined && result.jvm && result.android && unexpected(run, result).length === 0;
}

function cell(run: Run, name: string): string {
  const result = run.items[name];
  if (!result) return "";
  if (!result.jvm || !result.android) {
    return `does not compile (${[!result.jvm && "JVM", !result.android && "Android"].filter(Boolean).join(", ")})`;
  }
  if (result.tests === 0 && result.failed.length > 0) return "tests do not run";
  const failed = unexpected(run, result).length;
  if (failed > 0) return `${failed} of ${result.tests} tests fail`;
  if (result.tests === 0) return "✓ compiles, has no tests";
  const different = result.failed.length;
  return `✓ ${result.tests - different} test${result.tests - different === 1 ? "" : "s"}${different > 0 ? `, ${different} different` : ""}`;
}

function table(runs: Run[]): string {
  const line = (cells: string[]) => `| ${cells.join(" | ")} |`;
  const names = [...new Set(runs.flatMap((run) => Object.keys(run.items)))];
  return [
    line(["", ...runs.map((run) => `Compose ${run.compose}<br>Kotlin ${run.kotlin}<br>compileSdk ${run.compileSdk}`)]),
    line(["---", ...runs.map(() => "---")]),
    ...names.map((name) => line([name, ...runs.map((run) => cell(run, name))])),
    "",
    ...runs.flatMap((run) =>
      Object.entries(run.items).flatMap(([name, { failed }]) =>
        failed.map((failure) => `- ${run.compose}, ${name}: \`${failure}\` ${known(run.compose, failure)?.why ?? ""}`.trimEnd()),
      ),
    ),
  ].join("\n");
}

function savedRuns(dir: string): Run[] {
  const files = (readdirSync(dir, { recursive: true }) as string[]).filter((name) => name.endsWith(".json"));
  const runs: Run[] = files.map((name) => JSON.parse(readFileSync(join(dir, name), "utf8")));
  return runs.sort((a, b) => order(a.compose) - order(b.compose));
}

const [first, second, third] = process.argv.slice(2);
if (first === "--table" && second) {
  console.log(table(savedRuns(second)));
} else if (first === "--write" && second) {
  const runs = savedRuns(second);
  // CI tests the newest version with the module itself, so that one is not part of the matrix.
  const missing = rows.filter((row) => row.version !== newest && !runs.some((run) => run.compose === row.version));
  if (missing.length > 0) throw new Error(`No run of Compose ${missing.map((row) => row.version).join(", ")}`);
  const found = new Map<string, number>();
  for (const { name } of items) {
    let oldest = rows.length - 1;
    for (const run of runs.toReversed()) {
      if (!works(run, name)) break;
      oldest = order(run.compose);
    }
    found.set(name, oldest);
  }
  /** An item needs at least what the items it brings along need. */
  const needed = (item: Item): number => Math.max(found.get(item.name)!, ...dependenciesOf(item).map(needed));

  for (const item of items) {
    const { version } = rows[needed(item)];
    const file = join(registryRoot, item.name === "theme" ? "theme" : `${isScreen(item) ? "screens" : "components"}/${item.name}`, "item.json");
    const { name, title, description, type, minCompose: _, ...rest } = JSON.parse(readFileSync(file, "utf8"));
    writeFileSync(file, `${JSON.stringify({ name, title, description, type, minCompose: version, ...rest }, null, 2)}\n`);
    console.log(`${item.name}: Compose ${version}`);
  }
} else if (first && order(first) >= 0) {
  const run = readRun(first);
  if (second === "--out" && third) {
    mkdirSync(dirname(resolve(third)), { recursive: true });
    writeFileSync(third, `${JSON.stringify(run, null, 2)}\n`);
  }
  console.log(table([run]));
  const broken = items.filter((item) => order(item.minCompose ?? newest) <= order(first) && !works(run, item.name));
  // Tests of several components at once cannot run before all of them compile.
  const together = run.items.together;
  if (unexpected(run, together).length > 0 || (!together.jvm && items.every((item) => run.items[item.name].jvm))) {
    broken.push({ name: "together" });
  }
  for (const { name, minCompose = newest } of items) {
    if (works(run, name) && order(minCompose) > order(first)) {
      console.log(`::notice::${name} works with Compose ${first}, and says that it needs ${minCompose}.`);
    }
  }
  const silent = process.argv.includes("--strict") ? items.filter((item) => item.minCompose === undefined) : [];
  for (const { name } of silent) {
    console.error(`\n${name} has no minCompose in its item.json, so projects would be asked for the newest Compose.`);
    console.error(
      works(run, name)
        ? `It works with Compose ${first}. Set it to that.`
        : `It does not work with Compose ${first}. To see which version is the oldest that does: gh workflow run compat.yml --ref <branch>`,
    );
    process.exitCode = 1;
  }
  if (broken.length > 0) {
    console.error(`\nNo longer works with Compose ${first}: ${broken.map((item) => item.name).join(", ")}.`);
    console.error("Use an API that it has. If there is none, raise minCompose of the item; see tooling/compat/README.md.");
    process.exitCode = 1;
  }
} else {
  console.error(`Usage: bun report.ts <${rows.map((row) => row.version).join("|")}> [--out <file>] | --table <dir> | --write <dir>`);
  process.exitCode = 1;
}
