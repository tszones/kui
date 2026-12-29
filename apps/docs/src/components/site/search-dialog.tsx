import { useStaticSearch } from "fumadocs-core/search/client";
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
import { components } from "@/lib/registry";
import { titlesFirst } from "@/lib/search";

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

  const data = useMemo(() => search.data && titlesFirst(search.data, components), [search.data]);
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
