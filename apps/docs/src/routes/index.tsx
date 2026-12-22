import { createFileRoute, Link } from "@tanstack/react-router";
import type { ReactNode } from "react";
import { Command } from "@/components/docs/command";
import { Features } from "@/components/home/features";
import { Ownership } from "@/components/home/ownership";
import { Panels } from "@/components/home/panels";
import { Showcase } from "@/components/home/showcase";
import { buttonLink } from "@/components/site/button-link";
import { SiteFooter } from "@/components/site/site-footer";
import { pageMeta, site } from "@/lib/site";

export const Route = createFileRoute("/")({
  head: () => pageMeta({ title: site.title, path: "/" }),
  component: Home,
});

function Section({ title, text, children }: { title: string; text: string; children: ReactNode }) {
  return (
    <section className="mt-20 md:mt-28">
      <h2 className="text-3xl leading-tight font-semibold tracking-[-0.035em] text-balance md:text-4xl">{title}</h2>
      <p className="mt-3 mb-8 max-w-[56ch] text-base leading-7 text-pretty text-muted-foreground md:mb-10 md:text-lg">{text}</p>
      {children}
    </section>
  );
}

function Home() {
  return (
    <>
      <main className="mx-auto w-full max-w-324 px-4 pb-24 md:px-6 md:pb-32">
        <section className="pt-12 pb-10 md:pt-20 md:pb-14">
          <h1 className="max-w-[15em] text-[2.125rem] leading-[1.08] font-semibold tracking-[-0.045em] text-balance sm:text-5xl md:text-6xl">
            Compose Multiplatform components you own.
          </h1>
          <p className="mt-5 max-w-[54ch] text-base leading-7 text-pretty text-muted-foreground md:mt-6 md:text-lg md:leading-8">
            Restrained, Material-free components for Android, iOS, and Desktop. One command copies the Kotlin source into your project, yours to change.
          </p>
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <Link to="/docs/$" params={{ _splat: "installation" }} className={buttonLink()}>Get started</Link>
            <Link to="/docs/$" params={{ _splat: "components" }} className={buttonLink("outline")}>Browse components</Link>
            <Command className="my-0 h-10 w-full rounded-kui-md py-0 sm:w-60">kui add button</Command>
          </div>
        </section>

        <Panels />

        <Section title="The code lands in your repository" text="Kotlin UI is not a dependency you wait on. Add a component, open the file, and make it yours.">
          <Ownership />
        </Section>

        <Section title="Rendered by Compose" text="The same Kotlin components in a desktop window, light and dark.">
          <Showcase />
        </Section>

        <Section title="Small pieces, no lock-in" text="Take one button or the whole set. Everything reads from the same theme.">
          <Features />
        </Section>
      </main>
      <SiteFooter />
    </>
  );
}
