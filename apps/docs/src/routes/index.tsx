import { createFileRoute, Link } from "@tanstack/react-router";
import { ButtonPreview } from "@/components/button-preview";
import { CodeBlock } from "@/components/code-block";
import { buttonUsage } from "@/content/samples";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "Kotlin UI" },
      {
        name: "description",
        content: "Build beautiful Kotlin applications with source-owned components.",
      },
    ],
  }),
  component: HomePage,
});

const install = `bun tooling/cli/src/index.ts init
bun tooling/cli/src/index.ts add button
`;

const features = [
  {
    title: "Source-owned",
    body: "kui add is meant to copy Kotlin source into your repository. You edit it. Applications should not take a runtime dependency on core/ui.",
  },
  {
    title: "Compose Multiplatform",
    body: "Components are planned for commonMain first, with Android, iOS, and desktop source sets only where the platform actually differs. Those targets have not been compiled.",
  },
  {
    title: "Design tokens",
    body: "Neutral semantic colors, type, radius, spacing, elevation, and motion. Light and dark share one component API.",
  },
  {
    title: "AI-ready registry",
    body: "Each item has machine-readable files, Gradle dependencies, and registry dependencies. The index exists. The installer does not.",
  },
];

function HomePage() {
  return (
    <div>
      <section className="px-4 pt-12 pb-8 md:pt-16">
        <div className="mx-auto max-w-3xl text-center">
          <h1 className="text-4xl font-bold tracking-tight text-balance sm:text-5xl sm:leading-[1.1]">
            Build beautiful Kotlin applications with source-owned components.
          </h1>
          <p className="mx-auto mt-4 max-w-2xl text-base leading-7 text-muted-foreground sm:text-lg">
            A source-first component system for Compose Multiplatform. v0.1 is the scaffold: Neutral tokens, a Button preview, and the registry shape.
          </p>
        </div>
        <div className="mx-auto mt-8 min-w-0 max-w-2xl">
          <CodeBlock code={install} language="bash" />
          <p className="mt-3 text-center text-sm text-muted-foreground">
            Prints the registry plan. Does not copy files, and the packages are not published.
          </p>
        </div>
        <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
          <Link
            to="/docs/installation"
            className="inline-flex h-9 items-center rounded-full bg-primary px-4 text-sm font-medium text-primary-foreground hover:bg-primary/90"
          >
            Installation
          </Link>
          <Link
            to="/docs/components/button"
            className="inline-flex h-9 items-center rounded-full bg-secondary px-4 text-sm font-medium text-secondary-foreground hover:bg-secondary/80"
          >
            View Button
          </Link>
        </div>
      </section>

      <section className="mx-auto max-w-5xl px-4 pb-16" aria-labelledby="preview-heading">
        <h2 id="preview-heading" className="sr-only">
          Button preview
        </h2>
        <ButtonPreview />
        <p className="mt-3 text-center text-sm text-muted-foreground">
          React preview of the Neutral button. The Kotlin source is a scaffold and has not been compiled.
        </p>
      </section>

      <section className="border-t">
        <div className="mx-auto grid max-w-5xl gap-10 px-4 py-16 lg:grid-cols-[0.8fr_1.2fr] lg:items-start">
          <div>
            <h2 className="text-2xl font-semibold tracking-tight">The component lives in your project</h2>
            <p className="mt-3 text-[15px] leading-7 text-muted-foreground">
              The call below is the intended Kotlin API. <code className="font-mono text-foreground">KuiButton</code> does not paint yet. Copying it into an app is what <code className="font-mono text-foreground">kui add button</code> will do later, together with the theme files it depends on.
            </p>
          </div>
          <CodeBlock code={buttonUsage} language="kotlin" />
        </div>
      </section>

      <section className="border-t">
        <div className="mx-auto max-w-5xl px-4 py-16">
          <h2 className="text-2xl font-semibold tracking-tight">What this system is</h2>
          <dl className="mt-8 divide-y border-y">
            {features.map((feature) => (
              <div key={feature.title} className="grid gap-2 py-6 md:grid-cols-[12rem_1fr] md:gap-8">
                <dt className="font-medium">{feature.title}</dt>
                <dd className="text-[15px] leading-7 text-muted-foreground">{feature.body}</dd>
              </div>
            ))}
          </dl>
        </div>
      </section>
    </div>
  );
}
