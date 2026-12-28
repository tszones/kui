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

/**
 * Results come as a page followed by its matches. Pages named like the query go first: exact names, then prefixes. The title in
 * one word is there to be found, not to be read, so it is left out.
 */
export function titlesFirst({ query, items }: SearchResult): SearchResult {
  const name = squash(query);
  const groups: SearchResultItem[][] = [];
  for (const item of items) {
    if (item.type === "page" || groups.length === 0) groups.push([]);
    const group = groups.at(-1)!;
    const page = group[0];
    if (page?.type === "page" && item.type === "text" && item.content === inOneWord(page.content)) continue;
    group.push(item);
  }
  const rank = ([page]: SearchResultItem[]) => {
    const title = page?.type === "page" ? squash(page.content) : "";
    return title === name ? 0 : title.startsWith(name) ? 1 : 2;
  };
  return { query, items: groups.sort((a, b) => rank(a) - rank(b)).flat() };
}
