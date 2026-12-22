#!/usr/bin/env bun
// Writes lucide.json and LICENSE from the lucide-static package on npm.
//
//   bun tooling/icons/update.ts            the version in lucide.json, to check that the file is what npm has
//   bun tooling/icons/update.ts 1.95.0     another version

import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";

const dataPath = resolve(import.meta.dir, "lucide.json");
const version = process.argv[2] ?? (existsSync(dataPath) ? JSON.parse(readFileSync(dataPath, "utf8")).version : undefined);
if (!/^\d+\.\d+\.\d+$/.test(version ?? "")) throw new Error("Usage: bun tooling/icons/update.ts <version>");

const metadata = await (await fetch(`https://registry.npmjs.org/lucide-static/${version}`)).json();
const integrity: string = metadata.dist.integrity;
const tarball = await (await fetch(metadata.dist.tarball)).bytes();
const digest = `sha512-${new Bun.CryptoHasher("sha512").update(tarball).digest("base64")}`;
if (digest !== integrity) throw new Error(`The download does not match its checksum: ${digest}, expected ${integrity}`);

const files = await new Bun.Archive(tarball).files();
const text = async (path: string) => {
  const file = files.get(`package/${path}`);
  if (!file) throw new Error(`${path} is not in lucide-static ${version}`);
  return file.text();
};

const nodes: Record<string, unknown> = JSON.parse(await text("icon-nodes.json"));
const tags: Record<string, string[]> = JSON.parse(await text("tags.json"));

/** The shapes, without the attributes that are the same in every icon. */
async function readShapes(name: string): Promise<string> {
  const svg = await text(`icons/${name}.svg`);
  const [, root, shapes] = svg.match(/<svg([^>]*)>([\s\S]*)<\/svg>/) ?? [];
  const attributes = Object.fromEntries([...(root ?? "").matchAll(/([\w-]+)="([^"]*)"/g)].map(([, key, value]) => [key, value]));
  const expected = {
    viewBox: "0 0 24 24", fill: "none", stroke: "currentColor",
    "stroke-width": "2", "stroke-linecap": "round", "stroke-linejoin": "round",
  };
  for (const [key, value] of Object.entries(expected)) {
    if (attributes[key] !== value) throw new Error(`${name} has ${key}="${attributes[key]}" instead of "${value}"`);
  }
  return shapes!.trim().replace(/\s*\n\s*/g, "").replaceAll(" />", "/>");
}

const icons: Record<string, { shapes: string; tags: string[] }> = {};
const byShapes = new Map<string, string[]>();
for (const name of Object.keys(nodes).sort()) {
  const shapes = await readShapes(name);
  icons[name] = { shapes, tags: [...new Set(tags[name] ?? [])] };
  byShapes.set(shapes, [...(byShapes.get(shapes) ?? []), name]);
}

// The package has old names as copies of the file, without saying what the new name is.
const aliases: Record<string, string> = {};
for (const path of [...files.keys()].sort()) {
  const name = path.match(/^package\/icons\/(.+)\.svg$/)?.[1];
  if (!name || name in icons) continue;
  const same = byShapes.get(await readShapes(name)) ?? [];
  if (same.length !== 1) throw new Error(`${name} looks like ${same.length} icons: ${same.join(", ")}`);
  aliases[name] = same[0]!;
}

// One line for each icon, so that an update can be reviewed.
const lines = (record: Record<string, unknown>) =>
  Object.entries(record).map(([key, value]) => `${JSON.stringify(key)}: ${JSON.stringify(value)}`).join(",\n");
writeFileSync(
  dataPath,
  `{\n"version": ${JSON.stringify(version)},\n"integrity": ${JSON.stringify(integrity)},\n` +
    `"icons": {\n${lines(icons)}\n},\n"aliases": {\n${lines(aliases)}\n}\n}\n`,
);
writeFileSync(resolve(import.meta.dir, "LICENSE"), await text("LICENSE"));
console.log(`Lucide ${version}: ${Object.keys(icons).length} icons, ${Object.keys(aliases).length} old names.`);
