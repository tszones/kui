import geist from "@fontsource-variable/geist/files/geist-latin-wght-normal.woff2?url";
import geistMono from "@fontsource-variable/geist-mono/files/geist-mono-latin-wght-normal.woff2?url";
import { createRootRoute, HeadContent, Link, Outlet, Scripts, useNavigate, useRouterState } from "@tanstack/react-router";
import { createServerFn } from "@tanstack/react-start";
import { useFumadocsLoader } from "fumadocs-core/source/client";
import type { SharedProps } from "fumadocs-ui/contexts/search";
import { RootProvider } from "fumadocs-ui/provider/tanstack";
import { type ComponentProps, lazy, type ReactNode, Suspense, useEffect, useLayoutEffect, useState } from "react";
import { UmamiAnalytics } from "react-umami-analytics";
import { NotFound } from "@/components/site/not-found";
import type { Typed } from "@/components/site/search-dialog";
import { SiteHeader } from "@/components/site/site-header";
import { SiteShell } from "@/components/site/site-shell";
import { selectFoldedImports } from "@/lib/folded-imports";
import { notFoundTitle, site, umami } from "@/lib/site";
import { source } from "@/lib/source";
import { themeCss } from "@/lib/theme-css";
import { readStatsChoice, startVisits } from "@/lib/visits";
import appCss from "@/styles/app.css?url";

const LazySearchDialog = lazy(() => import("@/components/site/search-dialog").then((module) => ({ default: module.SearchDialog })));

/** The search engine loads on its own after the page. Keys pressed before its field has focus are kept here. */
function SearchDialog(props: SharedProps) {
  const [typed] = useState<Typed>(() => ({ text: "" }));
  const { open } = props;
  useLayoutEffect(() => {
    if (!open) return;
    const keep = (event: KeyboardEvent) => {
      if (event.key.length !== 1 || event.ctrlKey || event.metaKey || event.altKey || event.isComposing) return;
      if ((event.target as Element).closest('[role="dialog"]')) return;
      event.preventDefault();
      typed.text += event.key;
      typed.show?.(typed.text);
    };
    window.addEventListener("keydown", keep, true);
    return () => {
      window.removeEventListener("keydown", keep, true);
      typed.text = "";
    };
  }, [open, typed]);
  return (
    <Suspense>
      <LazySearchDialog {...props} typed={typed} />
    </Suspense>
  );
}

/** Fumadocs links, marked as the current page only on that page and not on every page below it. */
function DocsLink({ href = "", prefetch = true, ...props }: ComponentProps<"a"> & { prefetch?: boolean }) {
  if (href.startsWith("#")) return <a href={href} {...props} />;
  const { pathname, hash } = new URL(href, site.url);
  return <Link to={pathname as string} hash={hash.slice(1) || undefined} preload={prefetch ? "intent" : false} activeOptions={{ exact: true }} {...props} />;
}

const loadTree = createServerFn({ method: "GET" }).handler(async () => ({
  tree: await source.serializePageTree(source.getPageTree()),
}));

export const Route = createRootRoute({
  loader: () => loadTree(),
  staleTime: Number.POSITIVE_INFINITY,
  head: ({ match }) => ({
    meta: [
      { charSet: "utf-8" },
      { name: "viewport", content: "width=device-width, initial-scale=1" },
      { title: match.globalNotFound ? notFoundTitle : site.title },
      { name: "description", content: site.description },
      { property: "og:site_name", content: site.name },
      { property: "og:type", content: "website" },
      { property: "og:title", content: site.title },
      { property: "og:description", content: site.description },
      { property: "og:image", content: `${site.url}/og.png` },
      { property: "og:image:width", content: "1200" },
      { property: "og:image:height", content: "630" },
      { property: "og:image:alt", content: "Compose Multiplatform mobile components you own, next to a sign-in card and a release card" },
      { name: "twitter:card", content: "summary_large_image" },
    ],
    links: [
      { rel: "stylesheet", href: appCss },
      { rel: "icon", href: "/favicon.ico", sizes: "32x32" },
      { rel: "icon", href: "/favicon.svg", type: "image/svg+xml" },
      { rel: "apple-touch-icon", href: "/apple-touch-icon.png" },
      // Both faces are in the first screen of every page.
      ...[geist, geistMono].map((href) => ({ rel: "preload", as: "font", type: "font/woff2", crossOrigin: "anonymous" as const, href })),
    ],
  }),
  shellComponent: Document,
  component: Root,
  notFoundComponent: NotFound,
});

function Document({ children }: { children: ReactNode }) {
  return (
    <html lang="en" suppressHydrationWarning>
      <head>
        <style dangerouslySetInnerHTML={{ __html: themeCss }} />
        {/* Here because the router keeps only one meta tag per name. */}
        <meta name="theme-color" content="#FFFFFF" media="(prefers-color-scheme: light)" />
        <meta name="theme-color" content="#09090B" media="(prefers-color-scheme: dark)" />
        <HeadContent />
      </head>
      <body className="flex min-h-dvh flex-col">
        {children}
        <UmamiAnalytics
          enabled={import.meta.env.PROD}
          scriptUrl={umami.scriptUrl}
          websiteId={umami.websiteId}
          excludeHash
          excludeSearch
          domains={new URL(site.url).hostname}
          beforeSend="cleanVisit"
        />
        <Scripts />
      </body>
    </html>
  );
}

function Root() {
  const { tree } = useFumadocsLoader(Route.useLoaderData());
  const navigate = useNavigate();
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  useEffect(() => {
    const choice = readStatsChoice(location.href);
    // The privacy page says which choice is in effect.
    if (choice) void navigate({ to: "/privacy", replace: true });
    if (choice !== "off") startVisits();
  }, [navigate]);
  useEffect(selectFoldedImports, []);
  return (
    <RootProvider
      theme={{ storageKey: "kui-theme", hotKey: false }}
      search={{ SearchDialog }}
      components={{ Link: DocsLink }}
    >
      <SiteShell pathname={pathname} header={<SiteHeader tree={tree} />}>
        <Outlet />
      </SiteShell>
    </RootProvider>
  );
}
