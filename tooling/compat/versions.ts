#!/usr/bin/env bun
// Prints which Compose versions compat.yml has to run, as JSON.
//
//   bun versions.ts                 all of them but the newest, which CI tests
//   bun versions.ts --changed <     the one that a pull request gets, if any; reads the names of its files

import { resolve } from "node:path";
import { readSourceRegistry } from "../cli/src/registry";

type Item = { name: string; minCompose?: string; registryDependencies: string[] };

/**
 * The oldest version that a changed component promises to work with. The other versions run on main. None when nothing
 * has changed that an older version could mind. A new component does not say what it needs, so it starts at the oldest.
 */
export function versionsFor(files: string[], versions: string[], items: Item[]): string[] {
  const changed = new Set<Item>();
  for (const file of files) {
    const part = file.match(/^(?:registry|core\/ui\/src\/(?:common|jvm)(?:Main|Test)\/kotlin\/dev\/kui)\/(?:(?:components|screens)\/([^/]+)|(theme))\//);
    const name = part?.[2] ?? part?.[1]?.replaceAll("-", "");
    const item = items.find((one) => one.name.replaceAll("-", "") === name);
    if (item) changed.add(item);
    // Helpers of the tests, the list of versions, and this build matter to every component.
    else if (/^(?:core\/ui\/src\/(?:common|jvm)|registry\/registry\.json$|tooling\/compat\/|\.github\/workflows\/compat\.yml$)/.test(file)) {
      for (const one of items) changed.add(one);
    }
  }
  const promised = [...changed].map(({ minCompose }) => (minCompose ? versions.indexOf(minCompose) : 0));
  return versions.slice(0, -1).filter((_, at) => at === Math.min(...promised));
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
