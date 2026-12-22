import { Link } from "@tanstack/react-router";
import { Logo } from "./logo";

const columns = [
  {
    title: "Docs",
    links: [
      { to: "/docs", label: "Introduction" },
      { to: "/docs/installation", label: "Installation" },
      { to: "/docs/theming", label: "Theming" },
    ],
  },
  {
    title: "Components",
    links: [
      { to: "/docs/components", label: "Overview" },
      { to: "/docs/components/button", label: "Button" },
      { to: "/docs/components/card", label: "Card" },
    ],
  },
  {
    title: "Project",
    links: [{ to: "/docs/architecture", label: "Architecture" }],
  },
];

export function SiteFooter() {
  return (
    <footer className="border-t">
      <div className="mx-auto flex max-w-324 flex-col justify-between gap-10 px-4 py-12 sm:flex-row md:px-6">
        <div>
          <p className="flex items-center gap-2.5 text-[15px] font-semibold tracking-tight">
            <Logo /> Kotlin UI
          </p>
          <p className="mt-3 text-sm text-muted-foreground">Compose Multiplatform components you own.</p>
        </div>
        <div className="grid grid-cols-3 gap-8 sm:gap-16">
          {columns.map(({ title, links }) => (
            <nav key={title} aria-label={title}>
              <p className="text-sm font-medium">{title}</p>
              <ul className="mt-3 space-y-2">
                {links.map(({ to, label }) => (
                  <li key={to}>
                    <Link to={to as string} className="rounded-sm text-sm text-muted-foreground transition-colors hover:text-foreground">{label}</Link>
                  </li>
                ))}
              </ul>
            </nav>
          ))}
        </div>
      </div>
    </footer>
  );
}
