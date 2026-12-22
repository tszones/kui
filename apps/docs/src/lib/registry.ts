import registryJson from "@registry/registry.json";

export type RegistryFile = { path: string; target: string };
export type RegistryItem = {
  name: string;
  type: string;
  title: string;
  description: string;
  dependencies: string[];
  registryDependencies: string[];
  files: RegistryFile[];
  /** The oldest entry of `composeVersions` it works with. Missing until a new item has been tested with older ones. */
  minCompose?: string;
  /** `desktop` for what only works there. The CLI puts it in the source set for the desktop. */
  sourceSet?: "desktop";
};
export type KotlinSource = { code: string; html: string };

const items = [
  ...Object.values(import.meta.glob<RegistryItem>("../../../../registry/theme/item.json", { eager: true, import: "default" })),
  ...Object.values(import.meta.glob<RegistryItem>("../../../../registry/components/*/item.json", { eager: true, import: "default" })),
  ...Object.values(import.meta.glob<RegistryItem>("../../../../registry/screens/*/item.json", { eager: true, import: "default" })),
];

/** Everything but the theme, by title. */
export const components = items.filter(({ type }) => type === "registry:ui").sort((a, b) => a.title.localeCompare(b.title));

/** Whole pages of an app. */
export const screens = items.filter(({ type }) => type === "registry:screen").sort((a, b) => a.name.localeCompare(b.name));

export const registryVersion: string = registryJson.version;

/** Compose versions that components were tested with, oldest first, and what each needs around it. */
export const composeVersions = registryJson.composeVersions;

const newest = composeVersions[composeVersions.length - 1].version;
const age = (version = newest) => composeVersions.findIndex((row) => row.version === version);

/** The oldest Compose that an item and everything it brings along work with. */
export function minCompose(name: string): string {
  return composeVersions[Math.max(...resolveItems(name).map((item) => age(item.minCompose)))].version;
}

/** The oldest Compose that any component works with. */
export const oldestCompose = composeVersions[Math.min(...components.map(({ name }) => age(minCompose(name))))];

/** For projects without Compose: the newest version that does not ask for a compileSdk above 36, if the item works with it. */
export function suggestedCompose(name: string) {
  const usual = composeVersions.filter((row) => Number(row.androidCompileSdk) <= 36).at(-1)!;
  return composeVersions[Math.max(age(usual.version), age(minCompose(name)))];
}

/** The `sourceDir` in examples: what the CLI finds in a new multiplatform project with the package com.example.app. */
export const SOURCE_DIR = "shared/src/commonMain/kotlin/com/example/app";

/** The same for components that only work on the desktop. */
export const DESKTOP_SOURCE_DIR = SOURCE_DIR.replace("commonMain", "jvmMain");

export function getItem(name: string): RegistryItem {
  const item = items.find((entry) => entry.name === name);
  if (!item) throw new Error(`No registry item named "${name}"`);
  return item;
}

/** The item and everything it needs, dependencies first: the same order `kui add` writes them. */
export function resolveItems(name: string): RegistryItem[] {
  const order: RegistryItem[] = [];
  const seen = new Set<string>();
  const visit = (item: RegistryItem) => {
    if (seen.has(item.name)) return;
    seen.add(item.name);
    // A single icon is one more file next to KuiIcon, and has no entry here.
    for (const dependency of item.registryDependencies) visit(getItem(dependency.startsWith("icon/") ? "icon" : dependency));
    order.push(item);
  };
  visit(getItem(name));
  return order;
}

export function gradleModules(name: string): string[] {
  return [...new Set(resolveItems(name).flatMap((item) => item.dependencies))];
}

// Highlighted at build time, one lazy browser chunk per file. The Worker never needs them.
const sources: Record<string, () => Promise<unknown>> = import.meta.env.SSR
  ? {}
  : import.meta.glob("../../../../registry/**/*.kt", { query: "?highlight", import: "default" });

export function loadSource(path: string): Promise<KotlinSource> {
  const load = sources[`../../../../registry/${path}`];
  if (!load) return Promise.reject(new Error(`No registry source at ${path}`));
  return load() as Promise<KotlinSource>;
}
