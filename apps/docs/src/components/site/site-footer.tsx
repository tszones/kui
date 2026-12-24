import { Link } from "@tanstack/react-router";
import { site } from "@/lib/site";
import { Logo } from "./logo";

const linkClass = "rounded-sm text-sm text-muted-foreground transition-colors hover:text-foreground";

const columns = [
  {
    title: "Docs",
    links: [
      { to: "/docs", label: "Introduction" },
      { to: "/docs/installation", label: "Installation" },
      { to: "/docs/cli", label: "CLI" },
      { to: "/docs/theming", label: "Theming" },
      { to: "/mcp", label: "Connect to AI" },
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
      { href: site.repo, label: "GitHub" },
      { href: "https://www.npmjs.com/package/kui-kt", label: "npm kui-kt" },
      { href: "/llms.txt", label: "llms.txt" },
      { href: "https://github.com/tszones/kui/blob/main/LICENSE", label: "MIT License" },
    ],
  },
];

const subscribeAction = "https://lists.tszones.com/subscription/form";
const subscribeList = "e5eef315-9664-4585-8d6f-2c869671b644";

export function SiteFooter() {
  return (
    <footer className="border-t">
      <div className="mx-auto flex max-w-332 flex-col justify-between gap-10 px-4 py-12 sm:flex-row md:px-6 lg:px-10">
        <div>
          <p className="flex items-center gap-2.5 text-[15px] font-semibold tracking-tight">
            <Logo /> {site.name}
          </p>
          <p className="mt-3 text-sm text-muted-foreground">Compose Multiplatform components for mobile apps you own.</p>
        </div>
        <div className="grid grid-cols-3 gap-8 sm:gap-16">
          {columns.map(({ title, links }) => (
            <nav key={title} aria-label={title}>
              <p className="text-sm font-medium">{title}</p>
              <ul className="mt-3 space-y-2">
                {links.map((link) => (
                  <li key={link.label}>
                    {"href" in link ? (
                      <a href={link.href} className={linkClass}>{link.label}</a>
                    ) : (
                      <Link to={link.to as string} className={linkClass}>{link.label}</Link>
                    )}
                  </li>
                ))}
              </ul>
            </nav>
          ))}
        </div>
      </div>
      <section id="subscribe" aria-labelledby="subscribe-heading" className="mx-auto max-w-332 px-4 pb-12 md:px-6 lg:px-10">
        <h2 id="subscribe-heading" className="text-sm font-medium">Release notes</h2>
        <p className="mt-2 max-w-md text-sm text-muted-foreground">New releases and updates, sent occasionally. You will get a confirmation email.</p>
        <form action={subscribeAction} method="post" acceptCharset="utf-8" className="mt-4 flex max-w-md flex-wrap items-stretch gap-2">
          <input type="hidden" name="l" value={subscribeList} />
          <label htmlFor="subscribe-email" className="sr-only">Email address</label>
          <input
            id="subscribe-email"
            name="email"
            type="email"
            required
            autoComplete="email"
            inputMode="email"
            placeholder="you@example.com"
            className="h-9 min-w-0 flex-1 basis-48 rounded-lg border border-input bg-background px-3 text-sm text-foreground placeholder:text-muted-foreground"
          />
          <button type="submit" className="inline-flex h-9 shrink-0 items-center justify-center rounded-kui-md bg-primary px-4 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90">Subscribe</button>
          <input name="nonce" type="text" tabIndex={-1} autoComplete="off" aria-hidden="true" defaultValue="" style={{ position: "absolute", left: "-9999px", width: 1, height: 1, opacity: 0 }} />
        </form>
      </section>
      <p className="mx-auto max-w-332 px-4 pb-10 text-xs leading-5 text-pretty text-muted-foreground md:px-6 lg:px-10">
        Kotlin is a trademark of the Kotlin Foundation. {site.name} is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.
      </p>
    </footer>
  );
}
