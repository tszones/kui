export const docNav = [
  {
    title: "Getting Started",
    items: [
      { to: "/docs", label: "Introduction" },
      { to: "/docs/installation", label: "Installation" },
    ],
  },
  {
    title: "Theming",
    items: [{ to: "/docs/theming", label: "Design tokens" }],
  },
  {
    title: "Components",
    items: [{ to: "/docs/components/button", label: "Button" }],
  },
  {
    title: "Architecture",
    items: [{ to: "/docs/architecture", label: "Overview" }],
  },
] as const;

export type DocHref = (typeof docNav)[number]["items"][number]["to"];

export const headerNav = [
  { to: "/docs", label: "Docs" },
  { to: "/docs/components/button", label: "Components" },
  { to: "/docs/theming", label: "Theming" },
  { to: "/docs/architecture", label: "Architecture" },
] as const;

export function isDocItemActive(pathname: string, to: string) {
  if (to === "/docs") {
    return pathname === "/docs" || pathname === "/docs/introduction";
  }
  return pathname === to;
}

export function isHeaderActive(pathname: string, to: string) {
  if (to === "/docs") {
    return (
      pathname === "/docs" ||
      pathname === "/docs/introduction" ||
      pathname === "/docs/installation"
    );
  }
  return pathname === to || pathname.startsWith(`${to}/`);
}
