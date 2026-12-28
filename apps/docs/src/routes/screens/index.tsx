import { createFileRoute, Link } from "@tanstack/react-router";
import { ArrowRight } from "lucide-react";
import windows from "virtual:kui-screens";
import { WindowPicture } from "@/components/screens/window-picture";
import { SiteFooter } from "@/components/site/site-footer";
import { screens } from "@/lib/registry";
import { pageMeta, site } from "@/lib/site";

export const Route = createFileRoute("/screens/")({
  head: () =>
    pageMeta({
      title: `Screens – ${site.name}`,
      description: "Mobile screens for Compose Multiplatform: login, onboarding, paywall, orders, profile, and settings. One command copies the Kotlin source into your project.",
      path: "/screens",
    }),
  component: Screens,
});

function Screens() {
  return (
    <>
      <main className="mx-auto w-full max-w-332 flex-1 px-4 pb-20 md:px-6 lg:px-10">
        <div className="pt-10 pb-8 md:pt-14">
          <h1 className="text-3xl font-semibold tracking-[-0.035em] md:text-[2.75rem] md:leading-tight">Screens</h1>
          <p className="mt-3 max-w-2xl text-base leading-7 text-pretty text-muted-foreground">
            Mobile app page templates for phones and tablets. Each one is a state class and a function that draws it; desktop and web are extras.{" "}
            <a href="/docs/screens" className="rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current">
              How to use them
            </a>
          </p>
          <Link to="/pro" className="mt-2 inline-flex min-h-10 items-center gap-2 rounded-sm text-sm font-medium underline-offset-4 hover:underline">
            Try the Kui Pro inventory count in your browser <ArrowRight aria-hidden="true" className="size-4 shrink-0" />
          </Link>
        </div>
        <ul className="grid gap-6 md:grid-cols-2">
          {screens.map(({ name, title, description }) => (
            <li key={name} className="group relative overflow-hidden rounded-xl border transition-colors hover:border-foreground/25">
              <div className="aspect-8/5 overflow-hidden border-b">
                <WindowPicture window={windows[name]!.desktop} alt="" className="w-full" />
              </div>
              <div className="px-4 py-3">
                <h2 className="text-sm font-medium">
                  <Link to="/screens/$name" params={{ name }} className="after:absolute after:inset-0 -outline-offset-2">
                    {title}
                  </Link>
                </h2>
                <p className="mt-0.5 text-sm text-muted-foreground">{description}</p>
              </div>
            </li>
          ))}
        </ul>
      </main>
      <SiteFooter />
    </>
  );
}
