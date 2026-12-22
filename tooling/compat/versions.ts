#!/usr/bin/env bun
// Prints which Compose versions compat.yml has to run, as JSON.
//
//   bun versions.ts                 all of them but the newest, which CI tests
//   bun versions.ts --changed <     the ones that a pull request can break; reads the names of its files

import { resolve } from "node:path";
import { readSourceRegistry } from "../cli/src/registry";

type Item = { name: string; minCompose?: string; registryDependencies: string[] };

/**
 * The oldest version, and the oldest one that each changed component promises to work with: a component that needs
 * 1.10 is not tested by a run of 1.8. What builds on a changed component counts as changed too.
 */
export function versionsFor(files: string[], versions: string[], items: Item[]): string[] {
  const older = versions.slice(0, -1);
  const changed = new Set<string>();
  for (const file of files) {
    const part = file.match(/^(?:registry|core\/ui\/src\/(?:common|jvm)(?:Main|Test)\/kotlin\/dev\/kui)\/(?:components\/([^/]+)|(theme))\//);
    const name = part?.[2] ?? part?.[1]?.replaceAll("-", "");
    const item = items.find((one) => one.name.replaceAll("-", "") === name);
    if (item) changed.add(item.name);
    // Helpers of the tests, the list of versions, and this build matter to every component.
    else if (/^(?:core\/ui\/src\/|registry\/registry\.json$|tooling\/compat\/|\.github\/workflows\/compat\.yml$)/.test(file)) {
      for (const { name } of items) changed.add(name);
    }
  }
  const uses = (item: Item): boolean =>
    changed.has(item.name) || item.registryDependencies.some((other) => uses(items.find(({ name }) => name === other)!));
  const affected = items.filter(uses);
  // Only a run of every version tells what a new component needs.
  if (affected.some(({ minCompose }) => minCompose === undefined)) return older;
  return older.filter((version, at) => at === 0 || affected.some(({ minCompose }) => minCompose === version));
}

if (import.meta.main) {
  const registry = readSourceRegistry(resolve(import.meta.dir, "../../registry")) as {
    composeVersions: { version: string }[];
    items: Item[];
  };
  const versions = registry.composeVersions.map(({ version }) => version);
  const chosen = process.argv.includes("--changed")
    ? versionsFor((await Bun.stdin.text()).split("\n").filter(Boolean), versions, registry.items)
    : versions.slice(0, -1);
  console.log(JSON.stringify(chosen));
}
