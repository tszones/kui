import { type SearchResult, type SearchResultItem, useStaticSearch } from "fumadocs-core/search/client";
import {
  SearchDialog as Dialog,
  SearchDialogClose,
  SearchDialogContent,
  SearchDialogHeader,
  SearchDialogIcon,
  SearchDialogInput,
  SearchDialogList,
  SearchDialogOverlay,
} from "fumadocs-ui/components/dialog/search";
import type { SharedProps } from "fumadocs-ui/contexts/search";
import { useLayoutEffect, useMemo, useRef } from "react";

const squash = (text: string) => text.toLowerCase().replace(/[\s-]/g, "");

/** Results come as a page followed by its matches. Pages named like the query go first: exact names, then prefixes. */
function titlesFirst({ query, items }: SearchResult): SearchResult {
  const name = squash(query);
  const groups: SearchResultItem[][] = [];
  for (const item of items) {
    if (item.type === "page" || groups.length === 0) groups.push([]);
    groups.at(-1)!.push(item);
  }
  const rank = ([page]: SearchResultItem[]) => {
    const title = page?.type === "page" ? squash(page.content) : "";
    return title === name ? 0 : title.startsWith(name) ? 1 : 2;
  };
  return { query, items: groups.sort((a, b) => rank(a) - rank(b)).flat() };
}

/** Keys pressed before the field has focus. `show` is there while the dialog is open and loaded. */
export type Typed = { text: string; show?: (text: string) => void };

/** Searches the index built into `/search.json`, entirely in the browser. */
export function SearchDialog({ typed, ...props }: SharedProps & { typed: Typed }) {
  const search = useStaticSearch({ from: "/search.json" });
  const setText = useRef(search.onSearchChange);
  setText.current = search.onSearchChange;

  // Every search starts with only what was typed since it opened.
  const { open } = props;
  useLayoutEffect(() => {
    if (!open) return;
    typed.show = (text) => setText.current(text);
    typed.show(typed.text);
    return () => {
      typed.show = undefined;
    };
  }, [open, typed]);

  const data = useMemo(() => search.data && titlesFirst(search.data), [search.data]);
  return (
    <Dialog {...search} data={data} {...props}>
      <SearchDialogOverlay />
      <SearchDialogContent>
        <SearchDialogHeader>
          <SearchDialogIcon />
          <SearchDialogInput placeholder="Search" className="text-base" />
          <SearchDialogClose />
        </SearchDialogHeader>
        <SearchDialogList />
      </SearchDialogContent>
    </Dialog>
  );
}
