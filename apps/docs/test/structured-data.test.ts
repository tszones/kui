import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { faqEntries } from "../src/lib/faq";
import { breadcrumbs, pageMeta, site } from "../src/lib/site";

const faqMarkdown = readFileSync(resolve(import.meta.dir, "../content/docs/faq.mdx"), "utf8");

type Node = Record<string, unknown> & { "@type": string };

/** The JSON-LD of a page, parsed as a crawler reads it. `<` is escaped in the script, and JSON.parse turns it back. */
function jsonLd(head: ReturnType<typeof pageMeta>) {
  const scripts = ((head.scripts ?? []) as { type?: string; children?: string }[]).filter(({ type }) => type === "application/ld+json");
  expect(scripts.length).toBe(1);
  const text = scripts[0]!.children!;
  expect(text).not.toContain("</script");
  return JSON.parse(text) as { "@context": string; "@graph": Node[] };
}

const nodes = (graph: { "@graph": Node[] }, type: string) => graph["@graph"].filter((node) => node["@type"] === type);

/** The links of a head, by `rel`. */
const links = (head: ReturnType<typeof pageMeta>, rel: string) =>
  ((head.links ?? []) as { rel?: string; href?: string }[]).filter((link) => link.rel === rel).map((link) => link.href);

/** The question headings of the FAQ page, as written in the MDX it renders. */
const questions = [...faqMarkdown.matchAll(/^### (.+)$/gm)].map((match) => match[1]!);

test("every docs page has a BreadcrumbList from Home through Docs to the page", () => {
  const pages = [
    {
      path: "/docs",
      title: "Introduction",
      parents: [{ name: "Introduction", path: "/docs" }],
      trail: [
        { name: "Home", url: "https://kui.tszones.com/" },
        { name: "Docs", url: "https://kui.tszones.com/docs" },
      ],
    },
    {
      path: "/docs/faq",
      title: "FAQ",
      parents: [],
      trail: [
        { name: "Home", url: "https://kui.tszones.com/" },
        { name: "Docs", url: "https://kui.tszones.com/docs" },
        { name: "FAQ", url: "https://kui.tszones.com/docs/faq" },
      ],
    },
    {
      path: "/docs/components",
      title: "Components",
      parents: [{ name: "Introduction", path: "/docs" }],
      trail: [
        { name: "Home", url: "https://kui.tszones.com/" },
        { name: "Docs", url: "https://kui.tszones.com/docs" },
        { name: "Components", url: "https://kui.tszones.com/docs/components" },
      ],
    },
    {
      path: "/docs/components/button",
      title: "Button",
      parents: [
        { name: "Introduction", path: "/docs" },
        { name: "Components", path: "/docs/components" },
      ],
      trail: [
        { name: "Home", url: "https://kui.tszones.com/" },
        { name: "Docs", url: "https://kui.tszones.com/docs" },
        { name: "Components", url: "https://kui.tszones.com/docs/components" },
        { name: "Button", url: "https://kui.tszones.com/docs/components/button" },
      ],
    },
  ];

  for (const { path, title, parents, trail } of pages) {
    const head = pageMeta({
      title: `${title} – ${site.name}`,
      description: "A docs page.",
      path,
      markdown: `${path}.md`,
      article: true,
      breadcrumbs: breadcrumbs({ title, path, parents }),
    });
    const graph = jsonLd(head);
    const [list] = nodes(graph, "BreadcrumbList");
    expect(list?.["@id"]).toBe(`${site.url}${path}#breadcrumb`);
    const items = list?.itemListElement as { "@type": string; position: number; name: string; item: string }[];
    expect(items.map(({ position, name, item }) => ({ position, name, item }))).toEqual(trail.map(({ name, url }, index) => ({ position: index + 1, name, item: url })));
    expect(items.every((item) => item["@type"] === "ListItem")).toBe(true);
    // The trail ends at the page itself, at its canonical address, and no page appears twice.
    expect(new Set(items.map(({ item }) => item)).size).toBe(items.length);
    expect(items[items.length - 1]!.item).toBe(links(head, "canonical")[0]);
    expect(items.every(({ item }) => new URL(item).origin === site.url)).toBe(true);
    // The breadcrumbs sit beside the TechArticle and leave it and the canonical alone.
    expect(nodes(graph, "TechArticle").length).toBe(1);
    expect(links(head, "canonical")).toEqual([`${site.url}${path}`]);
    expect(nodes(graph, "FAQPage")).toEqual([]);
  }
});

test("the FAQ page has one question per heading it shows, with the answer's text", () => {
  const entries = faqEntries(faqMarkdown);
  const head = pageMeta({
    title: `FAQ – ${site.name}`,
    description: "Answers to common questions about Kui.",
    path: "/docs/faq",
    markdown: "/docs/faq.md",
    article: true,
    breadcrumbs: breadcrumbs({ title: "FAQ", path: "/docs/faq" }),
    faq: entries,
  });
  const graph = jsonLd(head);
  const [page] = nodes(graph, "FAQPage");
  expect(page?.["@id"]).toBe("https://kui.tszones.com/docs/faq#faq");
  expect(page?.["url"]).toBe("https://kui.tszones.com/docs/faq");
  const mainEntity = page?.mainEntity as { "@type": string; name: string; acceptedAnswer: { "@type": string; text: string } }[];
  expect(mainEntity.length).toBe(questions.length);
  expect(questions.length).toBeGreaterThan(0);
  expect(mainEntity.map((question) => question.name)).toEqual(questions);
  expect(mainEntity.every((question) => question["@type"] === "Question")).toBe(true);
  expect(mainEntity.every((question) => question.acceptedAnswer["@type"] === "Answer")).toBe(true);

  // Every answer is the page's paragraph as text: no Markdown left over, and it starts and ends where the page does.
  const paragraphs = faqMarkdown.split(/^### .+$/m).slice(1).map((section) => section.trim().split(/\n\s*\n/)[0]!);
  expect(paragraphs.length).toBe(questions.length);
  for (const [index, question] of mainEntity.entries()) {
    const text = question.acceptedAnswer.text;
    expect(text.length).toBeGreaterThan(0);
    expect(text).not.toContain("](");
    expect(text).not.toContain("`");
    expect(text).toBe(
      paragraphs[index]!
        .replace(/\[([^\]]+)\]\([^)]*\)/g, "$1")
        .replace(/`([^`]+)`/g, "$1")
        .replace(/\s+/g, " ")
        .trim(),
    );
  }
});

test("FAQ entries come from the Markdown they are read from", () => {
  expect(faqEntries("## Group\n\n### A question?\n\nSee [the page](/docs) and `kui.json`.\n\n### Another?\n\nTwo\nlines.\n")).toEqual([
    { question: "A question?", answer: "See the page and kui.json." },
    { question: "Another?", answer: "Two lines." },
  ]);
  // A question with no answer is not one a FAQPage can list.
  expect(faqEntries("### Without an answer\n\n## Next\n\n### With one\n\nYes.\n")).toEqual([{ question: "With one", answer: "Yes." }]);
  expect(faqEntries("No headings here.")).toEqual([]);
  // The page's entries follow the page: a question added to the MDX is one more in the data.
  expect(faqEntries(`${faqMarkdown}\n### A new question?\n\nA new answer.\n`).length).toBe(questions.length + 1);
});

test("pages without a trail keep their JSON-LD as it was", () => {
  const home = jsonLd(pageMeta({ title: site.title, path: "/", markdown: "/llms.txt" }));
  expect(home["@graph"].map((node) => node["@type"])).toEqual(["WebSite", "SoftwareSourceCode"]);
  expect(nodes(home, "SoftwareSourceCode")[0]?.keywords).toBe("kotlin, compose multiplatform, jetpack compose, shadcn, ui components");
  expect(site.title.length).toBeLessThanOrEqual(60);
  expect(site.title).toContain("shadcn");
  expect(site.description).toContain("shadcn/ui");
  expect(site.description).toContain("Kotlin");
  expect(site.description.length).toBeGreaterThanOrEqual(100);
  expect(site.description.length).toBeLessThanOrEqual(160);

  const themes = jsonLd(pageMeta({ title: `Themes – ${site.name}`, description: "Themes.", path: "/themes" }));
  expect(themes["@graph"].map((node) => node["@type"])).toEqual(["WebSite", "WebPage"]);
  expect(nodes(themes, "WebPage")[0]?.["@id"]).toBe("https://kui.tszones.com/themes#webpage");
});

test("the shadcn article names Kotlin and shadcn, and other articles do not", () => {
  const shadcn = jsonLd(
    pageMeta({
      title: `shadcn for Kotlin and Compose Multiplatform – ${site.name}`,
      description: "The shadcn page.",
      path: "/docs/shadcn-for-compose",
      article: true,
    }),
  );
  const article = nodes(shadcn, "TechArticle")[0];
  expect(article?.keywords).toBe("kotlin, compose multiplatform, jetpack compose, shadcn, shadcn/ui, ui components");
  expect(article?.about).toEqual([
    { "@type": "Thing", name: "shadcn/ui" },
    { "@type": "ComputerLanguage", name: "Kotlin" },
  ]);

  const button = jsonLd(pageMeta({ title: `Button – ${site.name}`, description: "A button.", path: "/docs/components/button", article: true }));
  expect(nodes(button, "TechArticle")[0]?.keywords).toBeUndefined();
  expect(nodes(button, "TechArticle")[0]?.about).toBeUndefined();
});

test("the docs route builds the trail and the FAQ from the page itself", () => {
  const route = readFileSync(resolve(import.meta.dir, "../src/routes/docs/$.tsx"), "utf8");
  // The sidebar names the pages above, the page's own Markdown says what it answers, and both reach the head.
  expect(route).toContain("source.getPageByUrl(path)");
  expect(route).toContain('page.data.getText("processed")');
  expect(route).toContain("faqEntries(");
  expect(route).toContain("breadcrumbs: loaderData.breadcrumbs");
  expect(route).toContain("faq: loaderData.faq");
});
