import type { SearchResult, SearchResultItem } from "fumadocs-core/search/client";
import type { AdvancedIndex } from "fumadocs-core/search/server";

const inOneWord = (title: string) => title.replace(/[\s/-]/g, "");
const squash = (text: string) => inOneWord(text).toLowerCase();

/**
 * What the search knows about a page. Rows of API tables read as noise in results, so everything under "API Reference" is found
 * by its headings only. The index knows whole words and how they start, so names like "Icon Button" and "shadcn/ui" are indexed as one word too.
 */
export function pageIndex({ url, title, description, structuredData: { headings, contents } }: Pick<AdvancedIndex, "url" | "title" | "description" | "structuredData">): AdvancedIndex {
  const start = headings.findIndex(({ id }) => id === "api-reference");
  const api = new Set(start < 0 ? [] : headings.slice(start).map(({ id }) => id));
  const text = contents.filter(({ heading, table }) => !(table && heading && api.has(heading)));
  const compact = inOneWord(title);
  const name = compact !== title ? [{ heading: undefined, content: compact }] : [];
  return { id: url, url, title, description, structuredData: { headings, contents: [...name, ...text] } };
}

type Component = { name: string; title: string };

function componentInQuery(query: string, components: Component[]) {
  const rest = query.replace(/(?:^|\s)shadcn(?:\/?ui|\s+ui)?(?=\s|$)/i, " ");
  if (rest === query) return;
  const name = rest.trim().toLowerCase().replace(/\s+/g, "-");
  return components.find((item) => item.name === name || item.name.replaceAll("-", "") === name);
}

// A mixed query can push either page past the search engine's result limit.
function pageLink(url: string, content: string, section: string): SearchResultItem {
  return {
    id: url,
    url,
    type: "page",
    content,
    breadcrumbs: ["Docs", section],
    hastContent: { type: "root", children: [{ type: "text", value: content }] },
  };
}

/**
 * Results come as a page followed by its matches. Pages named like the query go first: exact names, then prefixes. The title in
 * one word is there to be found, not to be read, so it is left out.
 */
export function titlesFirst({ query, items }: SearchResult, components: Component[]): SearchResult {
  const name = squash(query);
  const groups: SearchResultItem[][] = [];
  for (const item of items) {
    if (item.type === "page" || groups.length === 0) groups.push([]);
    const group = groups.at(-1)!;
    const page = group[0];
    if (page?.type === "page" && item.type === "text" && item.content === inOneWord(page.content)) continue;
    group.push(item);
  }
  const component = componentInQuery(query, components);
  if (component) {
    // Show both links before the guide's paragraphs, even on a narrow screen.
    const url = `/docs/components/${component.name}`;
    const guideUrl = "/docs/shadcn-for-compose";
    const page = groups.find(([item]) => item.id === url)?.[0] ?? pageLink(url, component.title, "Components");
    const guide = groups.find(([item]) => item.id === guideUrl) ?? [pageLink(guideUrl, "shadcn/ui for Kotlin and Jetpack Compose", "Getting Started")];
    const others = groups.filter(([item]) => item.id !== guideUrl && item.id !== url);
    return { query, items: [page, ...guide, ...others.flat()] };
  }
  const rank = ([page]: SearchResultItem[]) => {
    const title = page?.type === "page" ? squash(page.content) : "";
    return title === name ? 0 : title.startsWith(name) ? 1 : 2;
  };
  return { query, items: groups.sort((a, b) => rank(a) - rank(b)).flat() };
}
