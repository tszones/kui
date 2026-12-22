import { createRootRoute, HeadContent, Outlet, Scripts } from "@tanstack/react-router";
import { createServerFn } from "@tanstack/react-start";
import { useFumadocsLoader } from "fumadocs-core/source/client";
import type { SharedProps } from "fumadocs-ui/contexts/search";
import { RootProvider } from "fumadocs-ui/provider/tanstack";
import { lazy, type ReactNode, Suspense } from "react";
import { NotFound } from "@/components/site/not-found";
import { SiteHeader } from "@/components/site/site-header";
import { site } from "@/lib/site";
import { source } from "@/lib/source";
import { themeCss } from "@/lib/theme-css";
import appCss from "@/styles/app.css?url";

const LazySearchDialog = lazy(() => import("@/components/site/search-dialog").then((module) => ({ default: module.SearchDialog })));

/** The search engine only loads once someone opens search. */
function SearchDialog(props: SharedProps) {
  return (
    <Suspense>
      <LazySearchDialog {...props} />
    </Suspense>
  );
}

const loadTree = createServerFn({ method: "GET" }).handler(async () => ({
  tree: await source.serializePageTree(source.getPageTree()),
}));

export const Route = createRootRoute({
  loader: () => loadTree(),
  staleTime: Number.POSITIVE_INFINITY,
  head: () => ({
    meta: [
      { charSet: "utf-8" },
      { name: "viewport", content: "width=device-width, initial-scale=1" },
      { title: site.title },
      { name: "description", content: site.description },
      { name: "theme-color", content: "#FFFFFF", media: "(prefers-color-scheme: light)" },
      { name: "theme-color", content: "#09090B", media: "(prefers-color-scheme: dark)" },
      { property: "og:site_name", content: site.name },
      { property: "og:type", content: "website" },
      { property: "og:title", content: site.title },
      { property: "og:description", content: site.description },
      { property: "og:image", content: `${site.url}/og.png` },
      { property: "og:image:width", content: "1200" },
      { property: "og:image:height", content: "630" },
      { property: "og:image:alt", content: "Compose Multiplatform components you own, next to a sign-in card and a release card" },
      { name: "twitter:card", content: "summary_large_image" },
    ],
    links: [
      { rel: "stylesheet", href: appCss },
      { rel: "icon", href: "/favicon.svg", type: "image/svg+xml" },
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
        <HeadContent />
      </head>
      <body className="flex min-h-dvh flex-col">
        {children}
        <Scripts />
      </body>
    </html>
  );
}

function Root() {
  const { tree } = useFumadocsLoader(Route.useLoaderData());
  return (
    <RootProvider
      theme={{ storageKey: "kui-theme", hotKey: false }}
      search={{ SearchDialog }}
    >
      <SiteHeader tree={tree} />
      <Outlet />
    </RootProvider>
  );
}
