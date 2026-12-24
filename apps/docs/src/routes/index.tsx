import { createFileRoute, Link } from "@tanstack/react-router";
import type { ReactNode } from "react";
import versions from "virtual:kui-project";
import { Kui } from "@/components/docs/cli-setup";
import { Catalog } from "@/components/home/catalog";
import { Connect } from "@/components/home/connect";
import { Hero } from "@/components/home/hero";
import { Install } from "@/components/home/install";
import { Screens } from "@/components/home/screens";
import { buttonLink } from "@/components/site/button-link";
import { GitHubMark } from "@/components/site/logo";
import { SiteFooter } from "@/components/site/site-footer";
import { registryVersion } from "@/lib/registry";
import { pageMeta, site } from "@/lib/site";

export const Route = createFileRoute("/")({
  head: () => pageMeta({ title: site.title, path: "/", markdown: "/llms.txt" }),
  component: Home,
});

const heading = "text-3xl leading-tight font-semibold tracking-[-0.035em] text-balance md:text-[2.75rem]";

function Section({ title, text, children }: { title: string; text: ReactNode; children: ReactNode }) {
  return (
    <section className="mx-auto w-full max-w-332 px-4 pt-20 md:px-6 md:pt-32 lg:px-10">
      <div className="mb-6 flex flex-col gap-x-10 gap-y-2 md:mb-8 lg:flex-row lg:items-end lg:justify-between">
        <h2 className={heading}>{title}</h2>
        <p className="text-base leading-7 text-pretty text-muted-foreground lg:pb-1">{text}</p>
      </div>
      {children}
    </section>
  );
}

function Home() {
  return (
    <>
      <main>
        <Hero />
        <Connect />

        <Section title="One command, then it is your code" text="A file you changed is reported, not overwritten.">
          <Install />
        </Section>

        <Section title="Phones first, with the same components on desktop" text={
            <>
              Real screenshots from the Android and desktop Showcase apps.{" "}
              <Link to="/docs/$" params={{ _splat: "" }} hash="status" className="rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current">Platform status</Link>
            </>
          }>
          <Screens />
        </Section>

        <Section title="All components" text="Compose Foundation underneath, no Material.">
          <Catalog />
        </Section>

        <section className="mx-auto grid w-full max-w-332 items-end gap-x-16 gap-y-8 px-4 py-20 md:px-6 md:py-32 lg:px-10 lg:grid-cols-2">
          <div>
            <h2 className={heading}>Start with a button</h2>
            <p className="mt-3 text-sm leading-6 text-muted-foreground">
              {site.name} {registryVersion}, built with Kotlin {versions.kotlin} and Compose Multiplatform {versions.compose}
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <Link to="/docs/$" params={{ _splat: "installation" }} className={buttonLink()}>Read the docs</Link>
              <a href={site.repo} className={`${buttonLink("outline")} gap-2`}>
                <GitHubMark className="size-4" />
                GitHub
              </a>
            </div>
          </div>
          <Kui className="my-0 min-w-0">add button</Kui>
        </section>
      </main>
      <SiteFooter />
    </>
  );
}
