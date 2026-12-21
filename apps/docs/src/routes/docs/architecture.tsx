import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { directoryTree } from "@/content/samples";

export const Route = createFileRoute("/docs/architecture")({
  head: () => ({
    meta: [
      { title: "Architecture · Kotlin UI" },
      { name: "description", content: "Monorepo layout, source-first distribution, and the current phases." },
    ],
  }),
  component: ArchitecturePage,
});

const toc = [
  { id: "layout", label: "Layout" },
  { id: "boundary", label: "Source-first" },
  { id: "dependencies", label: "Dependencies" },
  { id: "phase", label: "Phases" },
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
          <code className="font-mono">core/ui</code> is for development and tests inside this repo. A user project should not depend on it. <code className="font-mono">registry/</code> holds the files the CLI copies, plus <code className="font-mono">registry.json</code>.
        </p>
        <p>
          <code className="font-mono">tooling/sync-registry.ts</code> republishes the matching <code className="font-mono">core/ui</code> files into <code className="font-mono">registry/</code> with <code className="font-mono">bun run registry:sync</code>. <code className="font-mono">bun run registry:check</code> fails if the two trees differ.
        </p>
      </DocSection>
      <DocSection id="dependencies" title="Dependencies">
        <p>
          <code className="font-mono">dependencies</code> are Gradle modules (Compose Runtime, Foundation, UI, Animation). <code className="font-mono">registryDependencies</code> are other items in this index. Theme depends on nothing in the registry; Button, Text, Surface, IconButton, Badge, and Separator depend on theme; Card depends on theme, text, and surface.
        </p>
        <p>
          The CLI resolves that graph in dependency order, deduplicates it, and detects cycles. It copies files into the directories from <code className="font-mono">kui.json</code>, skipping identical files and leaving differing files untouched as conflicts.
        </p>
      </DocSection>
      <DocSection id="phase" title="Phases">
        <ol>
          <li>Monorepo, registry index, and this docs site. Done; the site is deployed at <code className="font-mono">kui.tszones.com</code>.</li>
          <li>Neutral tokens and <code className="font-mono">KuiTheme</code> that provide colors through CompositionLocals. Done and tested.</li>
          <li><code className="font-mono">KuiButton</code> with a Desktop Showcase, compiling for JVM, Android, and iOS. Done; JVM tests pass, Android and iOS are compile-verified only and have not been run on a device or simulator.</li>
          <li>CLI copy of button and its theme dependency, without overwriting files the user edited. Done: real <code className="font-mono">init</code> and <code className="font-mono">add</code> with recursive dependencies, <code className="font-mono">--dry-run</code>, and conflict reporting.</li>
          <li>Further foundation components, phase 5. Wave 1 is done: <code className="font-mono">KuiTypography</code> tokens with <code className="font-mono">LocalKuiTypography</code>, <code className="font-mono">KuiText</code>, <code className="font-mono">KuiSurface</code>, <code className="font-mono">KuiIconButton</code>, <code className="font-mono">KuiBadge</code>, <code className="font-mono">KuiCard</code> with its subcomponents, and <code className="font-mono">KuiSeparator</code>, each with JVM tests and a registry item. Later waves are not started and this site does not list them as available.</li>
        </ol>
        <p>
          Longer notes for contributors are in <code className="font-mono">docs/architecture.md</code>. Gradle sync, JVM tests, and compilation are verified in this repository; Android and iOS have not been run on a device or simulator.
        </p>
      </DocSection>
    </DocPage>
  );
}
