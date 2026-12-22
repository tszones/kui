#!/usr/bin/env bun

import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { dirname, relative, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";
import { type ComposeRequirement, isScreen, itemPath, readSourceRegistry, validateHistory, validateIconIndex, validateIndex, validateItem } from "./cli/src/registry";
import { validateThemes } from "./cli/src/theme";
import { addVersion, type History, isTracked, readHistory } from "./history";
import { buildIcons } from "./icons/build";

type SourceFile = {
  path: string;
  target: string;
  type?: string;
};

type SourceItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  category?: string;
  dependencies?: string[];
  registryDependencies?: string[];
  minCompose?: string;
  sourceSet?: string;
  files: SourceFile[];
  [key: string]: unknown;
};

type SourceRegistry = {
  name: string;
  version: string;
  style?: string;
  description?: string;
  composeVersions?: (ComposeRequirement & { gradle?: string })[];
  items: SourceItem[];
};

type OutputFile = {
  path: string;
  target: string;
  type?: string;
  content?: string;
};

type OutputItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  category?: string;
  dependencies: string[];
  registryDependencies: string[];
  sourceSet?: string;
  files: OutputFile[];
  [key: string]: unknown;
};

const repoRoot = resolve(dirname(fileURLToPath(import.meta.url)), "..");

function argValue(flag: string): string | undefined {
  const index = process.argv.indexOf(flag);
  if (index >= 0) {
    const value = process.argv[index + 1];
    if (!value || value.startsWith("--")) fail(`${flag} requires a value`);
    return value;
  }
  const prefix = `${flag}=`;
  const match = process.argv.find((arg) => arg.startsWith(prefix));
  return match ? match.slice(prefix.length) : undefined;
}

const sourceRoot = resolve(argValue("--source") ?? resolve(repoRoot, "registry"));
const outDir = resolve(argValue("--out") ?? resolve(repoRoot, "dist/registry"));
const checkOnly = process.argv.includes("--check");
/** The site has to have the older versions. Without this flag a build that cannot read them goes on without. */
const requireHistory = process.argv.includes("--require-history");

function fail(message: string): never {
  console.error(`registry:build: ${message}`);
  process.exit(1);
}

function isInside(parent: string, child: string): boolean {
  const rel = relative(parent, child);
  return rel === "" || (!rel.startsWith("..") && !rel.startsWith(sep) && rel !== "..");
}

const registryPath = resolve(sourceRoot, "registry.json");
if (!existsSync(registryPath)) fail(`missing registry.json at ${registryPath}`);

let sourceRegistry: SourceRegistry;
try {
  sourceRegistry = readSourceRegistry(sourceRoot) as SourceRegistry;
} catch (error) {
  fail((error as Error).message);
}

if (!Array.isArray(sourceRegistry.items)) {
  fail(`items in ${registryPath} must be an array`);
}

const names = new Set<string>();
for (const item of sourceRegistry.items) {
  if (!item || typeof item.name !== "string" || item.name.trim() === "") {
    fail("every registry item needs a non-empty name");
  }
  if (names.has(item.name)) fail(`duplicate item name "${item.name}"`);
  names.add(item.name);
}

const itemsByName = new Map(sourceRegistry.items.map((item) => [item.name, item]));

// Icons are listed on their own: they would drown the components in `kui list`, and the CLI up to
// 0.2.0 refuses an index with more than 1000 items. A registry without KuiIcon cannot use them.
const icons = names.has("icon") ? buildIcons() : null;
const iconNames = new Set(icons?.icons.map(({ item }) => item.name));

/** The items of this registry that an item needs. A single icon needs KuiIcon. */
const dependenciesOf = (item: SourceItem) => (item.registryDependencies ?? []).map((name) => (iconNames.has(name) ? "icon" : name));

for (const item of sourceRegistry.items) {
  for (const dependency of dependenciesOf(item)) {
    if (!itemsByName.has(dependency)) {
      fail(`item "${item.name}" depends on unknown registry item "${dependency}"`);
    }
  }
}

const visiting = new Set<string>();
const visited = new Set<string>();

function assertAcyclic(name: string, trail: string[]): void {
  if (visited.has(name)) return;
  if (visiting.has(name)) {
    fail(`dependency cycle: ${[...trail, name].join(" -> ")}`);
  }
  visiting.add(name);
  const item = itemsByName.get(name)!;
  for (const dependency of dependenciesOf(item)) {
    assertAcyclic(dependency, [...trail, name]);
  }
  visiting.delete(name);
  visited.add(name);
}

for (const name of [...names].sort()) assertAcyclic(name, []);

// Oldest first. `gradle` only matters to tooling/compat.
const composeVersions = (sourceRegistry.composeVersions ?? []).map(({ gradle: _gradle, ...row }) => row);

/** The Compose that an item needs: what the matrix found, or the newest while it has not run yet. */
function composeRow(item: SourceItem): number {
  if (item.minCompose === undefined) return composeVersions.length - 1;
  const row = composeVersions.findIndex(({ version }) => version === item.minCompose);
  if (row < 0) fail(`item "${item.name}" has minCompose ${item.minCompose}, which is not in composeVersions`);
  for (const dependency of dependenciesOf(item)) {
    if (composeRow(itemsByName.get(dependency)!) > row) {
      fail(`item "${item.name}" has minCompose ${item.minCompose}, but "${dependency}" needs a newer Compose or has no minCompose yet. See tooling/compat/README.md`);
    }
  }
  return row;
}

function baseMetadata(item: SourceItem): Record<string, unknown> {
  const { files: _files, ...metadata } = item;
  const row = composeVersions[composeRow(item)];
  return { ...metadata, ...(row ? { minCompose: row.version, minCompileSdk: row.androidCompileSdk } : {}) };
}

function sortKeys(record: Record<string, unknown>): Record<string, unknown> {
  const ordered: Record<string, unknown> = {};
  for (const key of [
    "name",
    "title",
    "description",
    "type",
    "category",
    "dependencies",
    "registryDependencies",
    "variants",
    "sizes",
    "platforms",
  ]) {
    if (key in record && record[key] !== undefined) ordered[key] = record[key];
  }
  for (const key of Object.keys(record).sort()) {
    if (!(key in ordered) && record[key] !== undefined) ordered[key] = record[key];
  }
  return ordered;
}

const outputItems: OutputItem[] = [];
const builtFiles = new Map<string, string>();

for (const item of [...sourceRegistry.items].sort((a, b) => a.name.localeCompare(b.name))) {
  const files: OutputFile[] = [];
  for (const file of [...item.files].sort((a, b) => a.path.localeCompare(b.path))) {
    if (typeof file.target !== "string" || file.target.trim() === "") {
      fail(`item "${item.name}" has a file without target`);
    }
    if (file.target.startsWith("/") || file.target.split(/[\\/]/).includes("..")) {
      fail(`item "${item.name}" has unsafe target "${file.target}"`);
    }
    const sourcePath = resolve(sourceRoot, file.path);
    if (!isInside(sourceRoot, sourcePath)) {
      fail(`item "${item.name}" file path escapes registry: ${file.path}`);
    }
    if (!existsSync(sourcePath)) {
      fail(`item "${item.name}" is missing file ${file.path} (${sourcePath})`);
    }
    const content = readFileSync(sourcePath, "utf8");
    files.push({
      path: file.path,
      target: file.target,
      ...(file.type !== undefined ? { type: file.type } : {}),
      content,
    });
  }
  const metadata = sortKeys(baseMetadata(item)) as Record<string, unknown>;
  const outputItem: OutputItem = {
    ...(metadata as Omit<OutputItem, "name" | "title" | "description" | "type">),
    name: item.name,
    title: item.title,
    description: item.description,
    type: item.type,
    ...(item.category !== undefined ? { category: item.category } : {}),
    dependencies: item.dependencies ?? [],
    registryDependencies: item.registryDependencies ?? [],
    files,
  };
  outputItems.push(outputItem);
}

// The CLI before 0.4 knows only one requirement for everything, so that is the highest.
const everything = composeVersions[Math.max(...sourceRegistry.items.map(composeRow))];

const index = {
  schemaVersion: 1,
  name: sourceRegistry.name,
  version: sourceRegistry.version,
  ...(sourceRegistry.style !== undefined ? { style: sourceRegistry.style } : {}),
  ...(sourceRegistry.description !== undefined
    ? { description: sourceRegistry.description }
    : {}),
  ...(everything ? { compose: everything, composeVersions } : {}),
  ...(icons ? { icons: { name: "Lucide", version: icons.version, count: icons.icons.length, homepage: "https://kui.tszones.com/icons" } } : {}),
  items: outputItems.map((item) => (isScreen(item) ? forOlderIndex(item) : indexEntry(item))),
  ...(outputItems.some(isScreen) ? { screens: outputItems.filter(isScreen).map(indexEntry) } : {}),
};

function indexEntry(item: OutputItem) {
  const { name, title, description, type, category, dependencies, registryDependencies } = item;
  const entry: Record<string, unknown> = {
    name,
    title,
    description,
    type,
    ...(category !== undefined ? { category } : {}),
    dependencies,
    registryDependencies,
    files: item.files.map((file) => ({
      path: file.path,
      target: file.target,
      ...(file.type !== undefined ? { type: file.type } : {}),
    })),
  };
  for (const key of ["variants", "sizes", "platforms", "minCompose", "minCompileSdk", "sourceSet"]) {
    if (key in item) entry[key] = item[key];
  }
  return entry;
}

/** The CLI before 0.7 checks the target of every file in the index, also for `kui diff`, and knows no screens. */
function forOlderIndex({ name, title, description, type }: OutputItem) {
  return { name, title, description, type, dependencies: [], registryDependencies: [], files: [] };
}

/**
 * The CLI before 0.6 ignores `sourceSet` and would put the files into common code, where they do not
 * compile, and the one before 0.7 knows no screens. It prints an invalid entry when it refuses an item,
 * so the entry says what to do.
 */
const forOlderCli = ({ name, title, description, type }: OutputItem) => ({
  name,
  title,
  description,
  type,
  dependencies: [`This needs a newer CLI. Run: npx kui-kt@latest add ${name}`],
  registryDependencies: [],
  files: [],
});

const json = (value: unknown) => `${JSON.stringify(value, null, 2)}\n`;

builtFiles.set("index.json", json(index));
for (const item of outputItems) {
  builtFiles.set(itemPath(item), json(item));
  if (itemPath(item) !== `${item.name}.json`) builtFiles.set(`${item.name}.json`, json(forOlderCli(item)));
}
const iconIndex = icons && {
  version: icons.version,
  icons: Object.fromEntries(icons.icons.map(({ name, tags }) => [name, tags])),
  aliases: icons.aliases,
};
if (icons) {
  builtFiles.set("icon/index.json", `${JSON.stringify(iconIndex)}\n`);
  for (const { item } of icons.icons) builtFiles.set(`${item.name}.json`, json(item));
}

// What `--theme` chooses from.
const themesPath = resolve(sourceRoot, "theme/themes.json");
if (existsSync(themesPath)) {
  try {
    builtFiles.set("themes.json", json(validateThemes(JSON.parse(readFileSync(themesPath, "utf8")), themesPath)));
  } catch (error) {
    fail((error as Error).message);
  }
}

// `kui update` merges with the version that was installed, so every version stays available. They come
// from git and not from the last build, so a deploy cannot lose one.
let past: { history: History; contents: Map<string, string> } | null = null;
let noHistory = "";
try {
  if (isTracked(sourceRoot)) past = readHistory(sourceRoot);
  else noHistory = `${sourceRoot} is not in a git repository`;
} catch (error) {
  noHistory = (error as Error).message;
}
if (past) {
  for (const item of outputItems) {
    // Not committed yet, or the same as the last version.
    for (const file of item.files) addVersion(past.history, past.contents, item.name, file.target, file.content!);
  }
  // Once a screen, always a screen: an item that is gone has only its targets to tell.
  const screens = new Set(Object.keys(past.history).filter((name) => Object.keys(past!.history[name]!).some((target) => target.startsWith("ui/screens/"))));
  const historyOf = (screen: boolean) => {
    const items = Object.fromEntries(Object.entries(past!.history).filter(([name]) => screens.has(name) === screen));
    return `${JSON.stringify({ schemaVersion: 1, items })}\n`;
  };
  builtFiles.set("history/index.json", historyOf(false));
  if (screens.size > 0) builtFiles.set("history/screens.json", historyOf(true));
  for (const [digest, content] of past.contents) builtFiles.set(`history/${digest}.kt`, content);
} else if (requireHistory) {
  fail(`cannot read the older versions: ${noHistory}`);
}

// Apply the same rules as the CLI, so nothing is published that it would refuse.
try {
  validateIndex(index, "index.json");
  for (const item of outputItems) validateItem(item, item.name, `${item.name}.json`);
  for (const name of ["history/index.json", "history/screens.json"]) if (builtFiles.has(name)) validateHistory(JSON.parse(builtFiles.get(name)!), name);
  if (icons) {
    validateIconIndex(iconIndex, "icon/index.json");
    for (const { item } of icons.icons) validateItem(item, item.name, `${item.name}.json`);
  }
} catch (error) {
  fail((error as Error).message);
}

/** Every file below `directory`, with forward slashes. */
function filesIn(directory: string): string[] {
  return readdirSync(directory, { recursive: true, withFileTypes: true })
    .filter((entry) => !entry.isDirectory())
    .map((entry) => relative(directory, resolve(entry.parentPath, entry.name)).split(sep).join("/"));
}

if (checkOnly) {
  for (const [name, expected] of builtFiles) {
    const path = resolve(outDir, name);
    if (!existsSync(path)) fail(`missing build output ${name} in ${outDir}`);
    if (readFileSync(path, "utf8") !== expected) {
      fail(`build output ${name} in ${outDir} is out of date`);
    }
  }
  for (const name of filesIn(outDir)) {
    if (!builtFiles.has(name)) fail(`unexpected build output ${name} in ${outDir}`);
  }
  console.log(`Registry build artifacts match source (${builtFiles.size} files).`);
} else {
  // The output directory is replaced, so only accept an empty one or a previous build.
  if (existsSync(outDir)) {
    const entries = filesIn(outDir);
    const isPreviousBuild =
      entries.includes("index.json") && entries.every((name) => /\.json$|^history\/[0-9a-f]{64}\.kt$/.test(name));
    if (entries.length > 0 && !isPreviousBuild) {
      fail(`refusing to replace ${outDir}: it contains files that are not registry artifacts`);
    }
  }
  if (existsSync(outDir)) rmSync(outDir, { recursive: true, force: true });
  for (const directory of new Set([...builtFiles.keys()].map((name) => dirname(resolve(outDir, name))))) mkdirSync(directory, { recursive: true });
  for (const [name, content] of builtFiles) {
    writeFileSync(resolve(outDir, name), content);
  }
  console.log(
    `Built registry (${outputItems.length} items${icons ? ` and ${icons.icons.length} icons` : ""}${past ? `, ${past.contents.size} file versions` : ""}) into ${relative(process.cwd(), outDir) || "."}`,
  );
  if (!past) console.log(`Without older versions, which \`kui update\` needs to merge: ${noHistory}`);
}
