#!/usr/bin/env bun
// Prints the tests that a pull request needs on an Android emulator, for platforms.yml: `all`, the names of the
// classes, or nothing. Reads the names of its files.
//
//   git diff --name-only origin/main... | bun tooling/device-tests.ts

import { existsSync } from "node:fs";
import { resolve } from "node:path";
import { readSourceRegistry } from "./cli/src/registry";

type Item = { name: string; registryDependencies: string[] };

/** Everything that opens over the page builds on these, and Android has the most to say about it. */
const SHARED = ["overlay", "modal"];

/**
 * The tests of each changed component, and each changed test: the JVM tests cover what builds on them. All of them for
 * the theme, the helpers of the tests, and the build. [tests] are the files with tests, below `dev/kui`.
 */
export function testsFor(files: string[], tests: string[], items: Item[]): string[] | "all" {
  const chosen = new Set<string>();
  const directory = (name: string) => name.replaceAll("-", "");
  const choose = (component: string) => {
    const own = tests.filter((test) => test.startsWith(`components/${component}/`));
    for (const test of own) chosen.add(test);
    if (own.length > 0) return;
    // A helper without tests is tested by the components that use it.
    const name = items.find((item) => directory(item.name) === component)?.name;
    for (const item of items) if (name && item.registryDependencies.includes(name)) choose(directory(item.name));
  };
  for (const file of files) {
    // A small one, to try the workflow itself.
    if (/^\.github\/(?:workflows\/platforms\.yml|scripts\/device-tests\.sh)$/.test(file)) choose("separator");
    if (/^(?:core\/ui\/|)(?:build|settings)\.gradle\.kts$|^gradle\.properties$|^gradle\//.test(file)) return "all";
    const [, source, path] = file.match(/^core\/ui\/src\/([^/]+)\/(?:kotlin\/dev\/kui\/)?(.+)$/) ?? [];
    if (!source || !/^(?:common|android)/.test(source)) continue;
    const component = path.match(/^components\/([^/]+)\//)?.[1];
    if (path.endsWith("Test.kt")) {
      if (tests.includes(path)) chosen.add(path);
    } else if (component && !SHARED.includes(component)) {
      choose(component);
    } else {
      return "all";
    }
  }
  return [...chosen].sort().map((path) => `dev.kui.${path.replace(/\.kt$/, "").replaceAll("/", ".")}`);
}

if (import.meta.main) {
  const root = resolve(import.meta.dir, "..");
  const sources = ["commonTest", "androidDeviceTest"].map((source) => resolve(root, "core/ui/src", source, "kotlin/dev/kui"));
  const tests = sources.filter(existsSync).flatMap((dir) => [...new Bun.Glob("**/*Test.kt").scanSync(dir)]);
  const { items } = readSourceRegistry(resolve(root, "registry")) as { items: Item[] };
  const chosen = testsFor((await Bun.stdin.text()).split("\n").filter(Boolean), tests, items);
  console.log(chosen === "all" ? chosen : chosen.join(","));
}
