import { Link } from "@tanstack/react-router";
import { site } from "@/lib/site";
import { Logo } from "./logo";

const columns = [
  {
    title: "Docs",
    links: [
      { to: "/docs", label: "Introduction" },
      { to: "/docs/installation", label: "Installation" },
      { to: "/docs/cli", label: "CLI" },
      { to: "/docs/theming", label: "Theming" },
    ],
  },
  {
    title: "Components",
    links: [
      { to: "/docs/components", label: "Overview" },
      { to: "/icons", label: "Icons" },
      { to: "/themes", label: "Themes" },
      { to: "/docs/components/button", label: "Button" },
      { to: "/docs/components/input", label: "Input" },
      { to: "/docs/components/card", label: "Card" },
    ],
  },
  {
    title: "Project",
    links: [
      { to: "/docs/architecture", label: "Architecture" },
      { to: "/privacy", label: "Privacy" },
    ],
  },
];

export function SiteFooter() {
  return (
    <footer className="border-t">
      <div className="mx-auto flex max-w-332 flex-col justify-between gap-10 px-4 py-12 sm:flex-row md:px-6 lg:px-10">
        <div>
          <p className="flex items-center gap-2.5 text-[15px] font-semibold tracking-tight">
            <Logo /> {site.name}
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
                {title === "Project" ? (
                  <li>
                    <a href={site.repo} className="rounded-sm text-sm text-muted-foreground transition-colors hover:text-foreground">GitHub</a>
                  </li>
                ) : null}
              </ul>
            </nav>
          ))}
        </div>
      </div>
      <p className="mx-auto max-w-332 px-4 pb-10 text-xs leading-5 text-pretty text-muted-foreground md:px-6 lg:px-10">
        Kotlin is a trademark of the Kotlin Foundation. {site.name} is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.
      </p>
    </footer>
  );
}
