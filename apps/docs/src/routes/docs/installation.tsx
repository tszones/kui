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
        content: "Install Kotlin UI source with the Bun CLI, plus the Gradle dependencies the components use.",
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
      description="Kotlin UI v0.1 is not a published package. The Bun CLI copies Kotlin source from this repository's registry into your project."
      toc={toc}
    >
      <DocSection id="status" title="Status">
        <p>
          There is no Maven coordinate for Kotlin UI and no npm package for the CLI. The CLI runs from this repository with Bun 1.4.3 and edits only the target project directory.
        </p>
      </DocSection>
      <DocSection id="cli" title="CLI">
        <p>
          The CLI is Bun, in <code className="font-mono">tooling/cli</code>. Run it from your Compose project directory, pointing at this repository's script, so <code className="font-mono">kui.json</code> and the copied files land in that project:
        </p>
        <CodeBlock code={installCommands} language="bash" />
        <p>
          <code className="font-mono">init</code> writes <code className="font-mono">kui.json</code> with the Neutral theme, multiplatform platform, and the configured <code className="font-mono">sourceDir</code>, <code className="font-mono">componentsDir</code>, and <code className="font-mono">themeDir</code>. It never overwrites an existing file. <code className="font-mono">add button</code> reads <code className="font-mono">kui.json</code> and <code className="font-mono">registry/registry.json</code>, resolves the <code className="font-mono">button</code> to <code className="font-mono">theme</code> registry dependency, creates parent directories, and copies theme files first and then button files. Files are placed under <code className="font-mono">sourceDir</code> using <code className="font-mono">themeDir</code> or <code className="font-mono">componentsDir</code>. <code className="font-mono">list</code> prints every registry item: <code className="font-mono">theme</code>, <code className="font-mono">button</code>, <code className="font-mono">text</code>, <code className="font-mono">surface</code>, <code className="font-mono">icon-button</code>, <code className="font-mono">badge</code>, <code className="font-mono">card</code>, and <code className="font-mono">separator</code>.
        </p>
        <p>
          Existing files are protected. An identical file is skipped. A file with different content is left untouched, listed as a conflict, and the command exits non-zero. <code className="font-mono">add button --dry-run</code> prints what would be written, skipped, or treated as a conflict without touching disk. The same applies to other items, for example <code className="font-mono">add card</code>, which installs its <code className="font-mono">theme</code>, <code className="font-mono">text</code>, and <code className="font-mono">surface</code> dependencies first.
        </p>
      </DocSection>
      <DocSection id="gradle" title="Gradle">
        <p>
          Copied components compile against Compose itself, not against <code className="font-mono">:core:ui</code>. The modules a user project needs:
        </p>
        <CodeBlock code={gradleDeps} language="kotlin" />
        <p>These coordinates are synced and compiled in this repository: JVM tests pass and the Showcase compiles; Android and iOS targets compile but have not been run on a device or simulator.</p>
      </DocSection>
      <DocSection id="versions" title="Versions">
        <ul>
          <li>Kotlin 2.5.0</li>
          <li>Compose Multiplatform 1.13.0</li>
          <li>Gradle 9.8.1 (wrapper committed)</li>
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
