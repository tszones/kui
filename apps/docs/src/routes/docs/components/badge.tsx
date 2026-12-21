import { createFileRoute } from "@tanstack/react-router";
import { BadgePreview } from "@/components/badge-preview";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { badgeSource, badgeUsage } from "@/content/samples";

export const Route = createFileRoute("/docs/components/badge")({
  head: () => ({
    meta: [
      { title: "Badge · Kotlin UI" },
      { name: "description", content: "Non-interactive status or label badge with Default, Secondary, Outline, and Destructive variants." },
    ],
  }),
  component: BadgePage,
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
  ["variant", "KuiBadgeVariant", "Default", "Default, Secondary, Outline, Destructive."],
  ["content", "@Composable () -> Unit", "—", "Badge label. Read LocalKuiBadgeContentColor inside the slot for the variant foreground."],
];

function BadgePage() {
  return (
    <DocPage
      title="Badge"
      description="Displays a short status or label. Badges are non-interactive. The preview is React, using the Neutral tokens. The Kotlin KuiBadge in registry/components/badge is implemented with Compose Foundation and covered by JVM tests."
      toc={toc}
    >
      <DocSection id="preview" title="Preview">
        <BadgePreview />
      </DocSection>
      <DocSection id="installation" title="Installation">
        <p>
          Run <code className="font-mono">kui init</code> in your project first, then add the badge from your project directory:
        </p>
        <CodeBlock code={"bun /path/to/kotlin-ui/tooling/cli/src/index.ts add badge\n"} language="bash" />
        <p>
          <code className="font-mono">badge</code> declares a registry dependency on <code className="font-mono">theme</code>. The CLI installs the theme files first and then the badge files. Existing files with different content are left untouched and reported as conflicts with a non-zero exit; <code className="font-mono">--dry-run</code> previews the copy.
        </p>
      </DocSection>
      <DocSection id="usage" title="Usage">
        <CodeBlock code={badgeUsage} language="kotlin" />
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
          Distribution files <code className="font-mono">registry/components/badge/files/KuiBadge.kt</code> and <code className="font-mono">KuiBadgeVariant.kt</code>. The excerpt below shows the variant color mapping, border handling, and content color CompositionLocal.
        </p>
        <CodeBlock code={badgeSource} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
