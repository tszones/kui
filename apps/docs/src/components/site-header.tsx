"use client";

import { Link, useRouterState } from "@tanstack/react-router";
import { Menu, Moon, Search, Sun, X } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { docNav, headerNav, isHeaderActive } from "@/lib/nav";
import { cn } from "@/components/ui";

function Mark() {
  return (
    <svg viewBox="0 0 32 32" className="size-6" aria-hidden="true">
      <rect width="32" height="32" rx="8" className="fill-primary" />
      <path
        d="M11 8v16M11 16l9-8M11 16l9 8"
        className="stroke-primary-foreground"
        strokeWidth="2.4"
        strokeLinecap="square"
        strokeLinejoin="miter"
        fill="none"
      />
    </svg>
  );
}

export function SiteHeader() {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [searchOpen, setSearchOpen] = useState(false);
  const [seenPath, setSeenPath] = useState(pathname);

  if (seenPath !== pathname) {
    setSeenPath(pathname);
    setOpen(false);
    setSearchOpen(false);
  }

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setSearchOpen(true);
      }
      if (event.key === "Escape") {
        setSearchOpen(false);
        setOpen(false);
      }
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  const results = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return docNav.flatMap((group) =>
      group.items
        .filter((item) => !needle || item.label.toLowerCase().includes(needle) || group.title.toLowerCase().includes(needle))
        .map((item) => ({ ...item, group: group.title })),
    );
  }, [query]);

  function toggleTheme() {
    const dark = document.documentElement.classList.toggle("dark");
    localStorage.setItem("kui-theme", dark ? "dark" : "light");
  }

  return (
    <header className="sticky top-0 z-40 border-b bg-background">
      <div className="flex h-14 items-center gap-4 px-4 md:px-6">
        <Link to="/" className="flex items-center gap-2">
          <Mark />
          <span className="text-sm font-semibold tracking-tight">Kotlin UI</span>
          <span className="text-xs text-muted-foreground">v0.1</span>
        </Link>
        <nav className="hidden items-center gap-5 md:flex" aria-label="Primary">
          {headerNav.map((item) => (
            <Link
              key={item.to}
              to={item.to}
              aria-current={isHeaderActive(pathname, item.to) ? "page" : undefined}
              className={cn(
                "text-sm font-medium",
                isHeaderActive(pathname, item.to) ? "text-foreground" : "text-foreground/80 hover:text-foreground",
              )}
            >
              {item.label}
            </Link>
          ))}
        </nav>
        <div className="ml-auto flex items-center gap-2">
          <button
            type="button"
            onClick={() => setSearchOpen(true)}
            className="hidden h-8 w-64 items-center gap-2 rounded-full border bg-muted/60 px-3 text-sm text-muted-foreground lg:inline-flex"
          >
            <Search className="size-3.5 shrink-0" aria-hidden="true" />
            <span className="flex-1 truncate text-left">Search documentation...</span>
            <kbd className="font-mono text-[10px]">Ctrl K</kbd>
          </button>
          <button
            type="button"
            onClick={toggleTheme}
            aria-label="Toggle theme"
            className="inline-flex size-8 items-center justify-center rounded-md hover:bg-muted"
          >
            <Sun className="hidden size-4 dark:block" />
            <Moon className="size-4 dark:hidden" />
          </button>
          <button
            type="button"
            className="inline-flex size-8 items-center justify-center rounded-md hover:bg-muted md:hidden"
            aria-expanded={open}
            aria-controls="mobile-nav"
            aria-label={open ? "Close menu" : "Open menu"}
            onClick={() => setOpen((value) => !value)}
          >
            {open ? <X className="size-4" /> : <Menu className="size-4" />}
          </button>
        </div>
      </div>
      {open ? (
        <nav id="mobile-nav" className="border-t px-4 py-3 md:hidden" aria-label="Mobile">
          <button
            type="button"
            onClick={() => {
              setOpen(false);
              setSearchOpen(true);
            }}
            className="mb-3 flex h-9 w-full items-center gap-2 rounded-full border bg-muted/60 px-3 text-sm text-muted-foreground"
          >
            <Search className="size-3.5" aria-hidden="true" />
            Search documentation...
          </button>
          <ul className="space-y-4">
            {docNav.map((group) => (
              <li key={group.title}>
                <p className="px-2 text-xs text-muted-foreground">{group.title}</p>
                <ul className="mt-1">
                  {group.items.map((item) => (
                    <li key={item.to}>
                      <Link to={item.to} className="block rounded-md px-2 py-1.5 text-sm hover:bg-muted">
                        {item.label}
                      </Link>
                    </li>
                  ))}
                </ul>
              </li>
            ))}
          </ul>
        </nav>
      ) : null}
      {searchOpen ? (
        <div className="fixed inset-0 z-50 flex items-start justify-center bg-black/40 px-4 pt-[12vh]" role="presentation">
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Search documentation"
            className="w-full max-w-lg overflow-hidden rounded-xl border bg-background shadow-[var(--shadow-sm)]"
          >
            <div className="flex items-center gap-2 border-b px-3">
              <Search className="size-4 text-muted-foreground" aria-hidden="true" />
              <input
                autoFocus
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Search documentation..."
                className="h-11 w-full bg-transparent text-sm outline-none"
              />
              <button type="button" onClick={() => setSearchOpen(false)} className="text-xs text-muted-foreground">
                Close
              </button>
            </div>
            <ul className="max-h-80 overflow-y-auto p-2">
              {results.length === 0 ? (
                <li className="px-2 py-6 text-center text-sm text-muted-foreground">No matching page.</li>
              ) : (
                results.map((item) => (
                  <li key={item.to}>
                    <Link
                      to={item.to}
                      className="flex items-center justify-between rounded-md px-2 py-2 text-sm hover:bg-muted"
                    >
                      <span>{item.label}</span>
                      <span className="text-xs text-muted-foreground">{item.group}</span>
                    </Link>
                  </li>
                ))
              )}
            </ul>
          </div>
        </div>
      ) : null}
    </header>
  );
}
