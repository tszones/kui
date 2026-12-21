import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { gradleDeps, installCommands } from "@/content/samples";

export const Route = createFileRoute("/docs/installation")({
  head: () => ({
    meta: [
      { title: "Installation · Kotlin UI" },
      {
        name: "description",
        content: "v0.1 CLI commands and the Gradle dependencies components will need. Nothing is published yet.",
      },
    ],
  }),
  component: InstallationPage,
});

const toc = [
  { id: "status", label: "Status" },
  { id: "cli", label: "CLI" },
  { id: "gradle", label: "Gradle" },
  { id: "versions", label: "Versions" },
];

function InstallationPage() {
  return (
    <DocPage
      title="Installation"
      description="Kotlin UI v0.1 is an engineering scaffold. These commands describe the interface. They do not install a published package."
      toc={toc}
    >
      <DocSection id="status" title="Status">
        <p>
          There is no Maven coordinate for Kotlin UI and no npm package for the CLI. Running the commands below from this repository prints a plan. It does not modify another project.
        </p>
      </DocSection>
      <DocSection id="cli" title="CLI">
        <p>
          The CLI is Bun, in <code className="font-mono">tooling/cli</code>. From the repository root:
        </p>
        <CodeBlock code={installCommands} language="bash" />
        <p>
          <code className="font-mono">init</code> describes a future <code className="font-mono">kui.json</code> (Neutral, multiplatform, source directories). <code className="font-mono">add button</code> reads <code className="font-mono">registry/registry.json</code> and lists the theme dependency and the files it would copy. <code className="font-mono">list</code> prints <code className="font-mono">theme</code> and <code className="font-mono">button</code>.
        </p>
      </DocSection>
      <DocSection id="gradle" title="Gradle">
        <p>
          Copied components are expected to compile against Compose itself, not against <code className="font-mono">:core:ui</code>. The modules a user project will need:
        </p>
        <CodeBlock code={gradleDeps} language="kotlin" />
        <p>This repository has not run a Gradle sync, so these coordinates are the planned baseline, not a verified resolution.</p>
      </DocSection>
      <DocSection id="versions" title="Versions">
        <ul>
          <li>Kotlin 2.5.0</li>
          <li>Compose Multiplatform 1.13.0</li>
          <li>Gradle 9.8.1 (wrapper not generated)</li>
          <li>Android Gradle Plugin 9.4.1</li>
          <li>JDK 17</li>
        </ul>
        <p>
          AGP is 9.4.1 because that is the Kotlin 2.5.0 compatibility ceiling called out in the design note, not 9.5.0. The docs site itself does not use Gradle. It is installed and built with Bun.
        </p>
      </DocSection>
    </DocPage>
  );
}
