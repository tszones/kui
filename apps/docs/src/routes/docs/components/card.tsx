import { createFileRoute } from "@tanstack/react-router";
import { CardPreview } from "@/components/card-preview";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { cardSource, cardUsage } from "@/content/samples";

export const Route = createFileRoute("/docs/components/card")({
  head: () => ({
    meta: [
      { title: "Card · Kotlin UI" },
      { name: "description", content: "Card container built on Surface with Header, Title, Description, Content, and Footer subcomponents." },
    ],
  }),
  component: CardPage,
});

const toc = [
  { id: "preview", label: "Preview" },
  { id: "installation", label: "Installation" },
  { id: "usage", label: "Usage" },
  { id: "api", label: "API" },
  { id: "source", label: "Source" },
];

const rows = [
  ["KuiCard(modifier, content)", "Composable", "—", "Card surface with large radius, 1dp border, card background, inner padding, and spaced column layout."],
  ["KuiCardHeader(modifier, content)", "Composable", "—", "Groups title and description at the top with vertical spacing."],
  ["KuiCardTitle(text, modifier, color)", "Composable", "—", "Title text using the title typography token and card foreground color."],
  ["KuiCardDescription(text, modifier, color)", "Composable", "—", "Supporting text using body typography and muted foreground."],
  ["KuiCardContent(modifier, content)", "Composable", "—", "Main body slot."],
  ["KuiCardFooter(modifier, content)", "Composable", "—", "Action row aligned to the end with horizontal spacing."],
];

function CardPage() {
  return (
    <DocPage
      title="Card"
      description="A container for related content and actions. The preview is React, using the Neutral tokens. The Kotlin KuiCard in registry/components/card composes Surface and Text and is covered by JVM tests."
      toc={toc}
    >
      <DocSection id="preview" title="Preview">
        <CardPreview />
      </DocSection>
      <DocSection id="installation" title="Installation">
        <p>
          Run <code className="font-mono">kui init</code> in your project first, then add the card from your project directory:
        </p>
        <CodeBlock code={"bun /path/to/kotlin-ui/tooling/cli/src/index.ts add card\n"} language="bash" />
        <p>
          <code className="font-mono">card</code> declares registry dependencies on <code className="font-mono">theme</code>, <code className="font-mono">text</code>, and <code className="font-mono">surface</code>. The CLI installs them first and then the card files. Existing files with different content are left untouched and reported as conflicts with a non-zero exit; <code className="font-mono">--dry-run</code> previews the copy.
        </p>
      </DocSection>
      <DocSection id="usage" title="Usage">
        <CodeBlock code={cardUsage} language="kotlin" />
      </DocSection>
      <DocSection id="api" title="API">
        <div className="max-w-full overflow-x-auto rounded-xl border">
          <table className="w-full min-w-[36rem] border-collapse text-left text-sm">
            <thead className="bg-muted/50">
              <tr>
                {["Component", "Type", "Default", "Description"].map((heading) => (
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
                    <td key={`${row[0]}-${index}`} className={index < 2 ? "px-3 py-2 font-mono text-xs" : "px-3 py-2"}>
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
          Distribution file <code className="font-mono">registry/components/card/files/KuiCard.kt</code>, with companion files from the <code className="font-mono">text</code> and <code className="font-mono">surface</code> items installed through registry dependencies. The excerpt below shows the container, title, and description.
        </p>
        <CodeBlock code={cardSource} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
