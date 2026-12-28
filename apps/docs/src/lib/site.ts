import type { FaqEntry } from "./faq";

/** The product name. Everything on the site that shows it reads it from here. */
const name = "Kui";

export const site = {
  name,
  url: "https://kui.tszones.com",
  repo: "https://github.com/tszones/kui",
  title: `${name} – Build an Android app for your shadcn site`,
  description:
    "Start your Android app with a sign-in screen in your shadcn/ui or tweakcn colors. One command creates the project and gives you the Kotlin and Compose source.",
};

/** Umami analytics for production pages. The website ID is a public value. */
export const umami = {
  scriptUrl: "https://umami.tszones.com/script.js",
  websiteId: "4841386a-2006-4a2b-9f4e-f2b51f116675",
};

export const mainNav = [
  { to: "/docs", label: "Docs" },
  { to: "/docs/components", label: "Components" },
  { to: "/screens", label: "Screens" },
  { to: "/pro", label: "Pro" },
  { to: "/icons", label: "Icons" },
  { to: "/themes", label: "Themes" },
  { to: "/mcp", label: "MCP" },
] as const;

/** Longest matching entry wins, so `/docs/components/card` lights up Components and not Docs. */
export function activeNav(pathname: string): string | undefined {
  return mainNav
    .filter(({ to }) => pathname === to || pathname.startsWith(`${to}/`))
    .sort((a, b) => b.to.length - a.to.length)[0]?.to;
}

/** Docs pages share the Fumadocs docs layout, and their content is at `#nd-page`. */
export function isDocsPage(pathname: string): boolean {
  return pathname === "/docs" || pathname.startsWith("/docs/");
}

const schemaOrg = "https://schema.org";

/** A page in a breadcrumb trail, with the absolute address of that page. */
export type Breadcrumb = { name: string; url: string };

/**
 * The trail of a docs page: Home, Docs as the main navigation names it, the pages above this one in the sidebar, and
 * the page itself. The page at `/docs` is Docs already, so it is not listed twice.
 */
export function breadcrumbs({ title, path, parents = [] }: { title: string; path: string; parents?: { name: string; path: string }[] }): Breadcrumb[] {
  const absolute = (path: string) => `${site.url}${path}`;
  // `mainNav` is where the site says that `/docs` is called Docs.
  const docs = mainNav.find(({ to }) => to === "/docs")!;
  const trail: Breadcrumb[] = [
    { name: "Home", url: `${site.url}/` },
    { name: docs.label, url: absolute(docs.to) },
  ];
  for (const parent of parents) {
    const url = absolute(parent.path);
    if (!trail.some((crumb) => crumb.url === url)) trail.push({ name: parent.name, url });
  }
  const page = { name: title, url: absolute(path) };
  if (page.url !== trail[trail.length - 1]!.url) trail.push(page);
  return trail;
}

/** The site itself, referenced by its own `@id` from every page. */
function websiteNode() {
  return {
    "@type": "WebSite",
    "@id": `${site.url}/#website`,
    name: site.name,
    url: site.url,
    description: site.description,
    inLanguage: "en",
  };
}

/** The home page describes the site and the source it hands out. */
const homeData = {
  "@context": schemaOrg,
  "@graph": [
    websiteNode(),
    {
      "@type": "SoftwareSourceCode",
      "@id": `${site.url}/#source`,
      name: site.name,
      description: site.description,
      url: site.url,
      codeRepository: site.repo,
      sameAs: [site.repo, "https://www.npmjs.com/package/kui-kt"],
      programmingLanguage: "Kotlin",
      runtimePlatform: "Android, iOS, Desktop, Web",
      license: "https://opensource.org/license/mit",
      keywords: "kotlin, compose multiplatform, jetpack compose, shadcn, ui components",
      isPartOf: { "@id": `${site.url}/#website` },
    },
  ],
};

/** Where this page sits on the site, as a `BreadcrumbList`. */
function breadcrumbNode(url: string, trail: Breadcrumb[]) {
  return {
    "@type": "BreadcrumbList",
    "@id": `${url}#breadcrumb`,
    itemListElement: trail.map((crumb, index) => ({
      "@type": "ListItem",
      position: index + 1,
      name: crumb.name,
      item: crumb.url,
    })),
  };
}

/** The questions the page answers, as a `FAQPage`. */
function faqNode(url: string, faq: readonly FaqEntry[]) {
  return {
    "@type": "FAQPage",
    "@id": `${url}#faq`,
    url,
    inLanguage: "en",
    isPartOf: { "@id": `${site.url}/#website` },
    mainEntity: faq.map(({ question, answer }) => ({
      "@type": "Question",
      name: question,
      acceptedAnswer: { "@type": "Answer", text: answer },
    })),
  };
}

/**
 * JSON-LD that only one article needs. Kept here, not in frontmatter, so the docs page schema stays unchanged.
 * `about` names the subjects a crawler should connect to the page; `keywords` is the schema.org Text form.
 */
const articleSchema: Record<string, { keywords: string; about: { "@type": string; name: string }[] }> = {
  "/docs/shadcn-for-compose": {
    keywords: "kotlin, compose multiplatform, jetpack compose, shadcn, shadcn/ui, ui components",
    about: [
      { "@type": "Thing", name: "shadcn/ui" },
      { "@type": "ComputerLanguage", name: "Kotlin" },
    ],
  },
};

/** Every other page says what it is, which site it belongs to, and on docs pages that it is a technical article. */
function pageData({ title, description, url, article, breadcrumbs: trail = [], faq = [] }: { title: string; description: string; url: string; article: boolean; breadcrumbs?: Breadcrumb[]; faq?: readonly FaqEntry[] }) {
  // The `<title>` ends in the site name; the heading itself does not.
  const name = title.endsWith(` – ${site.name}`) ? title.slice(0, -` – ${site.name}`.length) : title;
  const common = {
    description,
    url,
    inLanguage: "en",
    isPartOf: { "@id": `${site.url}/#website` },
  };
  return {
    "@context": schemaOrg,
    "@graph": [
      websiteNode(),
      article
        ? { "@type": "TechArticle", "@id": `${url}#article`, headline: name, mainEntityOfPage: url, ...common, ...(articleSchema[new URL(url).pathname] ?? {}) }
        : { "@type": "WebPage", "@id": `${url}#webpage`, name, ...common },
      ...(trail.length > 0 ? [breadcrumbNode(url, trail)] : []),
      ...(faq.length > 0 ? [faqNode(url, faq)] : []),
    ],
  };
}

/** `markdown` is the address of the same page as Markdown. */
export function pageMeta({ title, description, path, markdown, article = false, breadcrumbs: trail, faq }: { title: string; description?: string; path: string; markdown?: string; article?: boolean; breadcrumbs?: Breadcrumb[]; faq?: readonly FaqEntry[] }) {
  const summary = description ?? site.description;
  const url = `${site.url}${path === "/" ? "" : path}`;
  const data = path === "/" ? homeData : pageData({ title, description: summary, url, article, breadcrumbs: trail, faq });
  return {
    meta: [
      { title },
      { name: "description", content: summary },
      { property: "og:title", content: title },
      { property: "og:description", content: summary },
      { property: "og:url", content: url },
    ],
    links: [{ rel: "canonical", href: url }, ...(markdown ? [{ rel: "alternate", type: "text/markdown", href: `${site.url}${markdown}` }] : [])],
    // JSON-LD; `<` is escaped so page text cannot close the script tag.
    scripts: [{ type: "application/ld+json", children: JSON.stringify(data).replace(/</g, "\\u003c") }],
  };
}

export const notFoundTitle = `Page not found – ${name}`;
