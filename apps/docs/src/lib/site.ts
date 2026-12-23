/** The product name. Everything on the site that shows it reads it from here. */
const name = "Kui";

export const site = {
  name,
  url: "https://kui.tszones.com",
  repo: "https://github.com/tszones/kui",
  title: `${name} – Compose Multiplatform components you own`,
  description:
    "Restrained, Material-free Compose Multiplatform components for Android, iOS, Desktop, and Web. One command copies the Kotlin source into your project.",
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
  { to: "/icons", label: "Icons" },
  { to: "/themes", label: "Themes" },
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
      isPartOf: { "@id": `${site.url}/#website` },
    },
  ],
};

/** Every other page says what it is, which site it belongs to, and on docs pages that it is a technical article. */
function pageData({ title, description, url, article }: { title: string; description: string; url: string; article: boolean }) {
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
        ? { "@type": "TechArticle", "@id": `${url}#article`, headline: name, mainEntityOfPage: url, ...common }
        : { "@type": "WebPage", "@id": `${url}#webpage`, name, ...common },
    ],
  };
}

/** `markdown` is the address of the same page as Markdown. */
export function pageMeta({ title, description, path, markdown, article = false }: { title: string; description?: string; path: string; markdown?: string; article?: boolean }) {
  const summary = description ?? site.description;
  const url = `${site.url}${path === "/" ? "" : path}`;
  const data = path === "/" ? homeData : pageData({ title, description: summary, url, article });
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
