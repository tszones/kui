import { readFileSync, readdirSync } from "node:fs";
import { join, relative, resolve, sep } from "node:path";
import type { Plugin } from "vite";
import type { McpData, McpFile, McpIconIndex, McpItem } from "../src/lib/mcp";

const VIRTUAL_ID = "virtual:kui-mcp-data";
const RESOLVED_ID = `\0${VIRTUAL_ID}`;
const SITE_URL = "https://kui.tszones.com";
const ALL_PLATFORMS = ["android", "ios", "desktop"];

type RawItem = {
  name: string;
  title: string;
  description: string;
  type: string;
  category?: string;
  platforms?: string[];
  dependencies?: string[];
  registryDependencies?: string[];
  minCompose?: string;
  sourceSet?: string;
  variants?: string[];
  sizes?: string[];
  example?: string[];
  files?: McpFile[];
};

type RawLucide = {
  version: string;
  icons: Record<string, { tags?: string[] }>;
  aliases?: Record<string, string>;
};

const ITEM_TYPES: Record<string, McpItem["type"]> = {
  "registry:ui": "component",
  "registry:screen": "screen",
  "registry:lib": "library",
  "registry:theme": "theme",
};

/** Every docs page the site renders, as `/docs/...` paths. */
function docsPaths(docsDir: string): string[] {
  const paths = new Set<string>();
  const walk = (directory: string) => {
    for (const entry of readdirSync(directory, { withFileTypes: true })) {
      const full = join(directory, entry.name);
      if (entry.isDirectory()) {
        walk(full);
      } else if (entry.name.endsWith(".mdx")) {
        const rel = relative(docsDir, full).split(sep).join("/").replace(/\.mdx$/, "");
        if (rel === "index") paths.add("/docs");
        else if (rel.endsWith("/index")) paths.add(`/docs/${rel.slice(0, -"/index".length)}`);
        else paths.add(`/docs/${rel}`);
      }
    }
  };
  walk(docsDir);
  return [...paths].sort();
}

function rawItems(registryDir: string): RawItem[] {
  const paths = [resolve(registryDir, "theme/item.json")];
  for (const kind of ["components", "screens"]) {
    const directory = resolve(registryDir, kind);
    for (const entry of readdirSync(directory, { withFileTypes: true })) {
      if (entry.isDirectory()) paths.push(join(directory, entry.name, "item.json"));
    }
  }
  return paths
    .map((path) => JSON.parse(readFileSync(path, "utf8")) as RawItem)
    .sort((left, right) => left.name.localeCompare(right.name));
}

function buildItem(raw: RawItem, docs: Set<string>): McpItem {
  const type = ITEM_TYPES[raw.type];
  if (!type) throw new Error(`Unknown registry item type ${raw.type} for ${raw.name}`);
  const docsUrl =
    type === "component"
      ? docs.has(`/docs/components/${raw.name}`)
        ? `${SITE_URL}/docs/components/${raw.name}.md`
        : undefined
      : type === "screen"
        ? `${SITE_URL}/docs/screens.md`
        : type === "theme"
          ? `${SITE_URL}/docs/theming.md`
          : undefined;
  const pageUrl = type === "screen" ? `${SITE_URL}/screens/${raw.name}` : undefined;
  return {
    name: raw.name,
    title: raw.title,
    description: raw.description,
    type,
    ...(raw.category === undefined ? {} : { category: raw.category }),
    platforms: raw.platforms ?? ALL_PLATFORMS,
    dependencies: raw.dependencies ?? [],
    registryDependencies: raw.registryDependencies ?? [],
    ...(raw.minCompose === undefined ? {} : { minCompose: raw.minCompose }),
    ...(raw.sourceSet === undefined ? {} : { sourceSet: raw.sourceSet }),
    ...(raw.variants === undefined ? {} : { variants: raw.variants }),
    ...(raw.sizes === undefined ? {} : { sizes: raw.sizes }),
    ...(raw.example === undefined ? {} : { example: raw.example }),
    files: (raw.files ?? []).map(({ path, target }) => ({ path, target })),
    ...(docsUrl === undefined ? {} : { docsUrl }),
    ...(pageUrl === undefined ? {} : { pageUrl }),
  };
}

/** The compact registry index that the MCP tools search, plus the docs whitelist and icon names. */
export function buildMcpData(repoRoot: string): McpData {
  const registryDir = resolve(repoRoot, "registry");
  const registry = JSON.parse(readFileSync(resolve(registryDir, "registry.json"), "utf8")) as { version: string };
  const docs = docsPaths(resolve(repoRoot, "apps/docs/content/docs"));
  const docSet = new Set(docs);
  const items = rawItems(registryDir).map((raw) => buildItem(raw, docSet));

  const lucide = JSON.parse(readFileSync(resolve(repoRoot, "tooling/icons/lucide.json"), "utf8")) as RawLucide;
  const tags: Record<string, string[]> = {};
  for (const name of Object.keys(lucide.icons).sort()) tags[name] = lucide.icons[name]!.tags ?? [];
  const aliases: Record<string, string> = {};
  for (const alias of Object.keys(lucide.aliases ?? {}).sort()) aliases[alias] = lucide.aliases![alias]!;
  const icons: McpIconIndex = { version: lucide.version, tags, aliases };

  return { version: registry.version, items, icons, docs };
}

/**
 * `virtual:kui-mcp-data` gives the MCP server its registry index at build time. Nothing is fetched from the site
 * while a Worker handles a request.
 */
export function kuiMcpData(repoRoot: string): Plugin {
  let data: McpData | undefined;
  return {
    name: "kui-mcp-data",
    resolveId(id) {
      if (id === VIRTUAL_ID) return RESOLVED_ID;
    },
    load(id) {
      if (id !== RESOLVED_ID) return;
      data ??= buildMcpData(repoRoot);
      return `export default JSON.parse(${JSON.stringify(JSON.stringify(data))});`;
    },
  };
}
