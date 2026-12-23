import { createFileRoute, notFound } from "@tanstack/react-router";
import { createServerFn } from "@tanstack/react-start";
import { DocsBody, DocsDescription, DocsPage, DocsTitle } from "fumadocs-ui/layouts/docs/page";
import { Suspense, use, useMemo } from "react";
import { mdxComponents } from "@/components/docs/mdx";
import { PageActions } from "@/components/docs/page-actions";
import { wrapLongNames } from "@/lib/long-names";
import { pageMeta, site } from "@/lib/site";
import { docsClient, source } from "@/lib/source";

const loadPage = createServerFn({ method: "GET" })
  .validator((slugs: string[]) => slugs)
  .handler(async ({ data: slugs }) => {
    const page = source.getPage(slugs);
    if (!page) throw notFound();
    return {
      path: page.path,
      url: page.url,
      title: page.data.heading ?? page.data.title ?? site.name,
      description: page.data.description,
      full: page.data.full ?? false,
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
    <DocsPage
      toc={contents}
      full={full}
      breadcrumb={{ enabled: false }}
      footer={{
        children: (
          <p className="mt-10 text-sm text-muted-foreground">
            <a href="/#subscribe" className="rounded-sm underline decoration-muted-foreground/40 underline-offset-4 transition-colors hover:text-foreground hover:decoration-current">Get Kui release notes by email</a>
          </p>
        ),
      }}
    >
      <DocsTitle>{title}</DocsTitle>
      <DocsDescription>{description}</DocsDescription>
      <PageActions url={url} />
      <DocsBody>
        <Body components={mdxComponents} />
      </DocsBody>
    </DocsPage>
  );
}
