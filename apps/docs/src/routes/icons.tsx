import { createFileRoute } from "@tanstack/react-router";
import { Search, X } from "lucide-react";
import { useDeferredValue, useEffect, useMemo, useRef, useState } from "react";
import first from "virtual:kui-first-icons";
import { suggestIcons } from "../../../../tooling/cli/src/suggest";
import { IconDetails } from "@/components/icons/icon-details";
import { IconGrid } from "@/components/icons/icon-grid";
import { type IconSet, searchIcons } from "@/components/icons/search";
import { SiteFooter } from "@/components/site/site-footer";
import { cn } from "@/lib/cn";
import { notFoundTitle, pageMeta, site } from "@/lib/site";

const count = first.count.toLocaleString("en-US");

const text = (value: unknown) => (typeof value === "string" && value !== "" ? value.slice(0, 100) : undefined);

export const Route = createFileRoute("/icons")({
  validateSearch: (search: Record<string, unknown>): { q?: string; icon?: string } => ({ q: text(search.q), icon: text(search.icon) }),
  head: ({ matches }) =>
    matches.some((match) => match.status === "notFound" || match.globalNotFound)
      ? { meta: [{ title: notFoundTitle }] }
      : pageMeta({
          title: `Icons – ${site.name}`,
          description: `${count} icons from Lucide for Compose Multiplatform. Each one is a short Kotlin file that you add by name.`,
          path: "/icons",
        }),
  component: Icons,
});

/** All icons, in a file of their own that the browser gets after the page. The server only draws the first ones. */
function useIcons(): { set: IconSet; complete: boolean; failed: boolean } {
  const [set, setSet] = useState<IconSet>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    if (import.meta.env.SSR) return;
    import("virtual:kui-icons").then((module) => setSet(module.default), () => setFailed(true));
  }, []);
  return { set: set ?? { icons: first.icons, aliases: {} }, complete: set !== undefined, failed };
}

function Icons() {
  const { q, icon: open } = Route.useSearch();
  const navigate = Route.useNavigate();
  const { set, complete, failed } = useIcons();
  const [query, setQuery] = useState(q ?? "");
  const deferred = useDeferredValue(query);
  const icons = useMemo(() => searchIcons(set, deferred), [set, deferred]);
  const input = useRef<HTMLInputElement>(null);
  const grid = useRef<HTMLDivElement>(null);
  const opener = useRef<HTMLElement>(null);

  // The address follows the search, so it can be shared. Back and forward change the search.
  const written = useRef(q ?? "");
  useEffect(() => {
    if ((q ?? "") !== written.current) {
      written.current = q ?? "";
      setQuery(q ?? "");
    }
  }, [q]);
  useEffect(() => {
    if (query === written.current) return;
    const timer = window.setTimeout(() => {
      written.current = query;
      void navigate({ search: (previous) => ({ ...previous, q: query || undefined }), replace: true, resetScroll: false });
    }, 300);
    return () => window.clearTimeout(timer);
  }, [query, navigate]);

  // The results of a new search start at the top.
  const lastSearch = useRef(deferred);
  useEffect(() => {
    if (lastSearch.current === deferred) return;
    lastSearch.current = deferred;
    const top = grid.current!.getBoundingClientRect().top;
    const bar = input.current!.closest("[data-bar]")!.getBoundingClientRect().bottom;
    if (top < bar) window.scrollBy({ top: top - bar, behavior: "instant" });
  }, [deferred]);

  function show(name: string) {
    opener.current = document.activeElement as HTMLElement | null;
    void navigate({ search: (previous) => ({ ...previous, icon: name }), resetScroll: false });
  }

  const suggestions = useMemo(() => {
    if (!complete || icons.length > 0) return [];
    return suggestIcons(deferred, { icons: new Map(set.icons.map(({ name, tags }) => [name, tags])), aliases: new Map(Object.entries(set.aliases)) });
  }, [complete, icons, deferred, set]);
  const selected = open === undefined ? undefined : set.icons.find(({ name }) => name === (set.aliases[open] ?? open));
  const waiting = !complete && deferred.trim() !== "";

  return (
    <>
      <main className="mx-auto w-full max-w-332 flex-1 px-4 pb-20 md:px-6 lg:px-10">
        <div className="pt-10 pb-4 md:pt-14">
          <h1 className="text-3xl font-semibold tracking-[-0.035em] md:text-[2.75rem] md:leading-tight">Icons</h1>
          <p className="mt-3 text-base leading-7 text-pretty text-muted-foreground">
            {count} icons from <a href="https://lucide.dev" className="rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current">Lucide</a>. Only the ones you add are in your app.
          </p>
        </div>
        <div data-bar className="sticky top-(--fd-banner-height) z-20 -mx-4 bg-background px-4 py-3 md:-mx-6 md:px-6 lg:-mx-10 lg:px-10">
          <div className="relative">
            <Search aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3.5 size-4 -translate-y-1/2 text-muted-foreground" />
            <input
              ref={input}
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              onKeyDown={(event) => {
                if (event.nativeEvent.isComposing) return;
                if (event.key === "Escape" && query) {
                  event.preventDefault();
                  setQuery("");
                } else if (event.key === "ArrowDown") {
                  event.preventDefault();
                  grid.current?.querySelector<HTMLElement>('[tabindex="0"]')?.focus();
                } else if (event.key === "Enter" && complete && query === deferred && icons[0] && query) {
                  show(icons[0].name);
                }
              }}
              placeholder="Search icons"
              aria-label="Search icons"
              autoComplete="off"
              autoCapitalize="off"
              autoCorrect="off"
              spellCheck={false}
              enterKeyHint="search"
              className="h-11 w-full rounded-lg border border-input bg-background pr-28 pl-10 text-base outline-offset-2 placeholder:text-muted-foreground [&::-webkit-search-cancel-button]:hidden"
            />
            <div className="absolute inset-y-0 right-1.5 flex items-center gap-1">
              <span role="status" className={cn("px-2 text-sm text-muted-foreground tabular-nums", waiting && "invisible")}>
                {deferred.trim() === "" ? count : icons.length.toLocaleString("en-US")}
                <span className="sr-only"> icons</span>
              </span>
              {query ? (
                <button
                  type="button"
                  aria-label="Clear search"
                  onClick={() => {
                    setQuery("");
                    input.current?.focus();
                  }}
                  className="inline-flex size-8 items-center justify-center rounded-md text-muted-foreground transition-colors hover:bg-accent hover:text-foreground"
                >
                  <X aria-hidden="true" className="size-4" />
                </button>
              ) : null}
            </div>
          </div>
        </div>
        {failed ? (
          <p className="py-16 text-center text-muted-foreground">Could not load the other icons. Reload the page to try again.</p>
        ) : null}
        <div className={cn("-mx-1.5 min-h-[60vh] pt-2", waiting && "opacity-50")}>
          <IconGrid icons={icons} complete={complete} onOpen={show} gridRef={grid} />
          {complete && icons.length === 0 ? (
            <div className="py-16 text-center">
              <p>No icons for “{deferred.trim()}”</p>
              {suggestions.length > 0 ? (
                <p className="mt-3 flex flex-wrap justify-center gap-2">
                  {suggestions.map((name) => (
                    <button key={name} type="button" onClick={() => setQuery(name)} className="rounded-lg border px-3 py-1.5 text-sm transition-colors hover:bg-accent">
                      {name}
                    </button>
                  ))}
                </p>
              ) : null}
            </div>
          ) : null}
        </div>
      </main>
      <SiteFooter />
      <IconDetails icon={selected} onClose={() => void navigate({ search: (previous) => ({ ...previous, icon: undefined }), resetScroll: false, replace: true })} returnFocus={opener} />
    </>
  );
}
