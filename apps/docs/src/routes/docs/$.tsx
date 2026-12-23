import { createFileRoute, notFound } from "@tanstack/react-router";
import { createServerFn } from "@tanstack/react-start";
import { DocsBody, DocsDescription, DocsPage, DocsTitle } from "fumadocs-ui/layouts/docs/page";
import { Suspense, use, useMemo } from "react";
import { mdxComponents } from "@/components/docs/mdx";
import { PageActions } from "@/components/docs/page-actions";
import { faqEntries } from "@/lib/faq";
import { wrapLongNames } from "@/lib/long-names";
import { breadcrumbs, pageMeta, site } from "@/lib/site";
import { docsClient, source } from "@/lib/source";

/** The pages above a docs page in the sidebar: `/docs/components` for `/docs/components/button`. */
function parentPages(url: string): { name: string; path: string }[] {
  const segments = url.split("/").filter(Boolean);
  const parents: { name: string; path: string }[] = [];
  for (let i = 1; i < segments.length; i++) {
    const path = `/${segments.slice(0, i).join("/")}`;
    const page = source.getPageByUrl(path);
    if (page) parents.push({ name: page.data.heading ?? page.data.title, path });
  }
  return parents;
}

const loadPage = createServerFn({ method: "GET" })
  .validator((slugs: string[]) => slugs)
  .handler(async ({ data: slugs }) => {
    const page = source.getPage(slugs);
    if (!page) throw notFound();
    const url = page.url;
    const title = page.data.heading ?? page.data.title ?? site.name;
    return {
      path: page.path,
      url,
      title,
      description: page.data.description,
      full: page.data.full ?? false,
      breadcrumbs: breadcrumbs({ title, path: url, parents: parentPages(url) }),
      // The page's own Markdown, the same text as its `.md` address, so the answers stay those the page shows.
      faq: url === "/docs/faq" ? faqEntries(await page.data.getText("processed")) : undefined,
    };
  });

export const Route = createFileRoute("/docs/$")({
  loader: async ({ params }) => {
    const data = await loadPage({ data: params._splat?.split("/").filter(Boolean) ?? [] });
    await docsClient.getPage(data.path)?.preload();
    return data;
  },
  staleTime: Number.POSITIVE_INFINITY,
  head: ({ loaderData }) =>
    loaderData
      ? pageMeta({
          title: `${loaderData.title} – ${site.name}`,
          description: loaderData.description,
          path: loaderData.url,
          markdown: `${loaderData.url}.md`,
          article: true,
          breadcrumbs: loaderData.breadcrumbs,
          faq: loaderData.faq,
        })
      : {},
  component: Page,
});

function Page() {
  const data = Route.useLoaderData();
  return (
    <Suspense>
      <Content key={data.path} {...data} />
    </Suspense>
  );
}

type ContentProps = { path: string; url: string; title: string; description?: string; full: boolean };

function Content({ path, url, title, description, full }: ContentProps) {
  const page = docsClient.getPage(path);
  if (!page) throw new Error(`Unknown docs page: ${path}`);
  const { toc } = use(page.load());
  const Body = page.body;
  const contents = useMemo(() => toc.map((item) => ({ ...item, title: wrapLongNames(item.title) })), [toc]);

  return (
    <DocsPage toc={contents} full={full} breadcrumb={{ enabled: false }}>
      <DocsTitle>{title}</DocsTitle>
      <DocsDescription>{description}</DocsDescription>
      <PageActions url={url} />
      <DocsBody>
        <Body components={mdxComponents} />
      </DocsBody>
    </DocsPage>
  );
}
