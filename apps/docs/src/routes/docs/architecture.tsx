import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { directoryTree } from "@/content/samples";

export const Route = createFileRoute("/docs/architecture")({
  head: () => ({
    meta: [
      { title: "Architecture · Kotlin UI" },
      { name: "description", content: "Monorepo layout, source-first distribution, and the v0.1 phase." },
    ],
  }),
  component: ArchitecturePage,
});

const toc = [
  { id: "layout", label: "Layout" },
  { id: "boundary", label: "Source-first" },
  { id: "dependencies", label: "Dependencies" },
  { id: "phase", label: "Phase 1" },
];

function ArchitecturePage() {
  return (
    <DocPage
      title="Architecture"
      description="One repository for the component sources, the registry, the Bun CLI, and this site. Gradle covers Kotlin. Bun covers JavaScript."
      toc={toc}
    >
      <DocSection id="layout" title="Layout">
        <CodeBlock code={directoryTree} language="text" />
        <p>
          <code className="font-mono">apps/docs</code> has its own <code className="font-mono">package.json</code> and <code className="font-mono">bun.lock</code>. The root <code className="font-mono">package.json</code> only exposes Bun scripts. It is not a workspace, so Gradle modules are not packages.
        </p>
      </DocSection>
      <DocSection id="boundary" title="Source-first">
        <p>
          <code className="font-mono">core/ui</code> is for development and tests inside this repo. A user project should not depend on it. <code className="font-mono">registry/</code> holds the files a later CLI would copy, plus <code className="font-mono">registry.json</code>.
        </p>
        <p>
          The two trees match by hand in v0.1. There is no generator that republishes <code className="font-mono">core/ui</code> into the registry.
        </p>
      </DocSection>
      <DocSection id="dependencies" title="Dependencies">
        <p>
          <code className="font-mono">dependencies</code> are Gradle modules (Compose Runtime, Foundation, UI). <code className="font-mono">registryDependencies</code> are other items in this index. Button depends on theme. Theme depends on nothing in the registry.
        </p>
        <p>The CLI prints that graph. It does not install it.</p>
      </DocSection>
      <DocSection id="phase" title="Phase 1">
        <ol>
          <li>Monorepo, registry index, and this docs site. In progress, this scaffold.</li>
          <li>Neutral tokens and <code className="font-mono">KuiTheme</code> that actually provide colors. Specified, not compiled.</li>
          <li>A Button that renders the same on Android, iOS, and desktop. Not started beyond the signature.</li>
          <li>CLI copy of button and its theme dependency, without overwriting files the user edited. Not started.</li>
          <li>Further foundation components. Not started. This site does not list them as available.</li>
        </ol>
        <p>
          Longer notes for contributors are in <code className="font-mono">docs/architecture.md</code>. Gradle, Android, and iOS have not been run.
        </p>
      </DocSection>
    </DocPage>
  );
}
