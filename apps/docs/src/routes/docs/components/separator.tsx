import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { SeparatorPreview } from "@/components/separator-preview";
import { separatorSource, separatorUsage } from "@/content/samples";

export const Route = createFileRoute("/docs/components/separator")({
  head: () => ({
    meta: [
      { title: "Separator · Kotlin UI" },
      { name: "description", content: "Horizontal or vertical 1dp divider using the Neutral border token." },
    ],
  }),
  component: SeparatorPage,
});

const toc = [
  { id: "preview", label: "Preview" },
  { id: "installation", label: "Installation" },
  { id: "usage", label: "Usage" },
  { id: "api", label: "API" },
  { id: "source", label: "Source" },
];

const rows = [
  ["modifier", "Modifier", "Modifier", "Compose modifier."],
  ["orientation", "KuiSeparatorOrientation", "Horizontal", "Horizontal fills width at 1dp high; Vertical fills height at 1dp wide."],
  ["color", "Color", "LocalKuiColors.current.border", "Divider color. Defaults to the theme border token."],
];

function SeparatorPage() {
  return (
    <DocPage
      title="Separator"
      description="A thin divider between groups of content. The preview is React, using the Neutral tokens. The Kotlin KuiSeparator in registry/components/separator is implemented with Compose Foundation and covered by JVM tests."
      toc={toc}
    >
      <DocSection id="preview" title="Preview">
        <SeparatorPreview />
      </DocSection>
      <DocSection id="installation" title="Installation">
        <p>
          Run <code className="font-mono">kui init</code> in your project first, then add the separator from your project directory:
        </p>
        <CodeBlock code={"bun /path/to/kotlin-ui/tooling/cli/src/index.ts add separator\n"} language="bash" />
        <p>
          <code className="font-mono">separator</code> declares a registry dependency on <code className="font-mono">theme</code>. The CLI installs the theme files first and then the separator files. Existing files with different content are left untouched and reported as conflicts with a non-zero exit; <code className="font-mono">--dry-run</code> previews the copy.
        </p>
      </DocSection>
      <DocSection id="usage" title="Usage">
        <CodeBlock code={separatorUsage} language="kotlin" />
      </DocSection>
      <DocSection id="api" title="API">
        <div className="max-w-full overflow-x-auto rounded-xl border">
          <table className="w-full min-w-[36rem] border-collapse text-left text-sm">
            <thead className="bg-muted/50">
              <tr>
                {["Prop", "Type", "Default", "Description"].map((heading) => (
                  <th key={heading} className="px-3 py-2 font-medium">
                    {heading}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((row) => (
                <tr key={row[0]} className="border-t">
                  {row.map((cell, index) => (
                    <td key={`${row[0]}-${index}`} className={index < 3 ? "px-3 py-2 font-mono text-xs" : "px-3 py-2"}>
                      {cell}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </DocSection>
      <DocSection id="source" title="Source">
        <p>
          Distribution files <code className="font-mono">registry/components/separator/files/KuiSeparator.kt</code> and <code className="font-mono">KuiSeparatorOrientation.kt</code>. The separator is marked decorative and cleared from accessibility semantics.
        </p>
        <CodeBlock code={separatorSource} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
