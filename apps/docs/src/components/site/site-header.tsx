import { Link, useRouterState } from "@tanstack/react-router";
import type { Root } from "fumadocs-core/page-tree";
import { useSearchContext } from "fumadocs-ui/contexts/search";
import { useTheme } from "fumadocs-ui/provider/base";
import { Moon, Search, Sun } from "lucide-react";
import { cn } from "@/lib/cn";
import { activeNav, mainNav, site } from "@/lib/site";
import { GitHubMark, Logo } from "./logo";
import { MobileNav } from "./mobile-nav";

export const iconButton =
  "inline-flex size-9 shrink-0 items-center justify-center rounded-lg text-muted-foreground transition-colors hover:bg-accent hover:text-foreground [&_svg]:size-4";

export function SiteHeader({ tree }: { tree: Root }) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const active = activeNav(pathname);
  const { hotKey, setOpenSearch } = useSearchContext();
  const { resolvedTheme, setTheme } = useTheme();

  return (
    <header className="sticky top-0 z-30 h-(--fd-banner-height) border-b bg-background">
      <div className={cn("mx-auto flex h-full items-center px-4 md:px-6", pathname === "/" ? "max-w-332 lg:px-10" : "max-w-(--fd-layout-width)")}>
        <Link to="/" className="flex items-center gap-2.5 rounded-md text-[15px] font-semibold tracking-tight">
          <Logo />
          {site.name}
        </Link>
        <nav aria-label="Main" className="ml-8 flex items-center gap-6 max-md:hidden">
          {mainNav.map(({ to, label }) => (
            <Link
              key={to}
              to={to as string}
              activeOptions={{ exact: true }}
              aria-current={active === to ? "true" : undefined}
              className={cn("rounded-sm text-sm transition-colors hover:text-foreground", active === to ? "font-medium text-foreground" : "text-muted-foreground")}
            >
              {label}
            </Link>
          ))}
        </nav>
        <div className="ml-auto flex items-center gap-1">
          <button
            type="button"
            onClick={() => setOpenSearch(true)}
            className="mr-1 flex h-9 w-60 items-center gap-2 rounded-lg border bg-subtle px-3 text-sm text-muted-foreground transition-colors hover:border-foreground/25 hover:text-foreground max-md:hidden"
          >
            <Search aria-hidden="true" className="size-4" />
            Search
            <kbd className="ml-auto flex gap-1 font-mono text-xs">
              {hotKey.map(({ display }, index) => (
                <span key={index}>{display}</span>
              ))}
            </kbd>
          </button>
          <button type="button" aria-label="Search" onClick={() => setOpenSearch(true)} className={cn(iconButton, "md:hidden")}>
            <Search aria-hidden="true" />
          </button>
          <a href={site.repo} aria-label="GitHub" className={iconButton}>
            <GitHubMark />
          </a>
          <button type="button" aria-label="Toggle theme" onClick={() => setTheme(resolvedTheme === "dark" ? "light" : "dark")} className={iconButton}>
            <Moon aria-hidden="true" className="dark:hidden" />
            <Sun aria-hidden="true" className="hidden dark:block" />
          </button>
          <MobileNav tree={tree} pathname={pathname} />
        </div>
      </div>
    </header>
  );
}
