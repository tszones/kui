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

/** Searches the index built into `/search.json`, entirely in the browser. */
export function SearchDialog(props: SharedProps) {
  const search = useStaticSearch({ from: "/search.json" });
  const { open } = props;
  const text = useRef("");
  text.current = search.search;
  const setText = useRef(search.onSearchChange);
  setText.current = search.onSearchChange;

  // Every search starts empty, and keys pressed before the field has focus still count.
  useLayoutEffect(() => {
    if (!open) return;
    setText.current((text.current = ""));
    const typeAhead = (event: KeyboardEvent) => {
      if (event.key.length !== 1 || event.ctrlKey || event.metaKey || event.altKey || event.isComposing) return;
      if ((event.target as Element).closest('[role="dialog"]')) return;
      event.preventDefault();
      setText.current((text.current += event.key));
    };
    window.addEventListener("keydown", typeAhead, true);
    return () => window.removeEventListener("keydown", typeAhead, true);
  }, [open]);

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
