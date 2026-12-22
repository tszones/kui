import registryJson from "@registry/registry.json";

export type RegistryFile = { path: string; target: string };
export type RegistryItem = {
  name: string;
  type: string;
  title: string;
  dependencies: string[];
  registryDependencies: string[];
  files: RegistryFile[];
};
export type KotlinSource = { code: string; html: string };

const items = registryJson.items as RegistryItem[];

/** Everything but the theme, by title. */
export const components = items.filter(({ type }) => type === "registry:ui").sort((a, b) => a.title.localeCompare(b.title));

export const registryVersion: string = registryJson.version;

/** Default `sourceDir` written by `kui init`. */
export const SOURCE_DIR = "composeApp/src/commonMain/kotlin";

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
    for (const dependency of item.registryDependencies) visit(getItem(dependency));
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
