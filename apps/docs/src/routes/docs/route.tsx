import { createFileRoute, getRouteApi, Outlet } from "@tanstack/react-router";
import { useFumadocsLoader } from "fumadocs-core/source/client";
import { DocsLayout } from "fumadocs-ui/layouts/docs";
import { NotFound } from "@/components/site/not-found";
import { SiteFooter } from "@/components/site/site-footer";
import { notFoundTitle } from "@/lib/site";

const root = getRouteApi("__root__");

export const Route = createFileRoute("/docs")({
  head: ({ match }) => (match.status === "notFound" ? { meta: [{ title: notFoundTitle }] } : {}),
  component: DocsShell,
  notFoundComponent: NotFound,
});

function DocsShell() {
  const { tree } = useFumadocsLoader(root.useLoaderData());
  return (
    <>
      <DocsLayout
        tree={tree}
        nav={{ enabled: false }}
        searchToggle={{ enabled: false }}
        themeSwitch={{ enabled: false }}
        sidebar={{ collapsible: false }}
        tabs={false}
        containerProps={{ className: "min-h-[calc(100dvh-var(--fd-banner-height))]" }}
      >
        <Outlet />
      </DocsLayout>
      <SiteFooter />
    </>
  );
}
