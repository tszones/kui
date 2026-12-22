/** The product name. Everything on the site that shows it reads it from here. */
const name = "Kui";

export const site = {
  name,
  url: "https://kui.tszones.com",
  repo: "https://github.com/tszones/kui",
  title: `${name} – Compose Multiplatform components you own`,
  description:
    "Restrained, Material-free Compose Multiplatform components for Android, iOS, and Desktop. One command copies the Kotlin source into your project.",
};

export const mainNav = [
  { to: "/docs", label: "Docs" },
  { to: "/docs/components", label: "Components" },
  { to: "/screens", label: "Screens" },
  { to: "/icons", label: "Icons" },
  { to: "/docs/theming", label: "Theming" },
] as const;

/** Longest matching entry wins, so `/docs/components/card` lights up Components and not Docs. */
export function activeNav(pathname: string): string | undefined {
  return mainNav
    .filter(({ to }) => pathname === to || pathname.startsWith(`${to}/`))
    .sort((a, b) => b.to.length - a.to.length)[0]?.to;
}

/** `markdown` is the address of the same page as Markdown. */
export function pageMeta({ title, description, path, markdown }: { title: string; description?: string; path: string; markdown?: string }) {
  const summary = description ?? site.description;
  const url = `${site.url}${path === "/" ? "" : path}`;
  return {
    meta: [
      { title },
      { name: "description", content: summary },
      { property: "og:title", content: title },
      { property: "og:description", content: summary },
      { property: "og:url", content: url },
    ],
    links: [{ rel: "canonical", href: url }, ...(markdown ? [{ rel: "alternate", type: "text/markdown", href: `${site.url}${markdown}` }] : [])],
  };
}

export const notFoundTitle = `Page not found – ${name}`;
