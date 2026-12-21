import { createFileRoute } from "@tanstack/react-router";
import { ButtonPreview } from "@/components/button-preview";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { buttonSource, buttonUsage } from "@/content/samples";

export const Route = createFileRoute("/docs/components/button")({
  head: () => ({
    meta: [
      { title: "Button · Kotlin UI" },
      { name: "description", content: "Neutral button variants, sizes, disabled, loading, and focus. Distributed as Kotlin source." },
    ],
  }),
  component: ButtonPage,
});

const toc = [
  { id: "preview", label: "Preview" },
  { id: "installation", label: "Installation" },
  { id: "usage", label: "Usage" },
  { id: "api", label: "API" },
  { id: "source", label: "Source" },
];

const rows = [
  ["onClick", "() -> Unit", "—", "Invoked when the control is activated."],
  ["modifier", "Modifier", "Modifier", "Compose modifier."],
  ["variant", "KuiButtonVariant", "Default", "Default, Secondary, Outline, Ghost, Destructive, Link."],
  ["size", "KuiButtonSize", "Medium", "Small, Medium, Large, Icon."],
  ["enabled", "Boolean", "true", "When false, input is ignored."],
  ["loading", "Boolean", "false", "Busy state. Ignores clicks, draws a spinner, and sets stateDescription to Loading."],
  ["content", "@Composable () -> Unit", "—", "Label or custom content. KuiButtonText draws a label using the button's content color and text style."],
];

function ButtonPage() {
  return (
    <DocPage
      title="Button"
      description="Displays a button that triggers an action. The preview is React, using the Neutral tokens. The Kotlin KuiButton in registry/components/button is implemented with Compose Foundation and covered by JVM tests."
      toc={toc}
    >
      <DocSection id="preview" title="Preview">
        <ButtonPreview showLink />
      </DocSection>
      <DocSection id="installation" title="Installation">
        <p>
          Run <code className="font-mono">kui init</code> in your project first, then add the button from your project directory:
        </p>
        <CodeBlock code={"bun /path/to/kotlin-ui/tooling/cli/src/index.ts add button\n"} language="bash" />
        <p>
          <code className="font-mono">button</code> declares a registry dependency on <code className="font-mono">theme</code>. The CLI installs the theme files first and then the button files. Existing files with different content are left untouched and reported as conflicts with a non-zero exit; <code className="font-mono">--dry-run</code> previews the copy.
        </p>
      </DocSection>
      <DocSection id="usage" title="Usage">
        <CodeBlock code={buttonUsage} language="kotlin" />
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
          Distribution file <code className="font-mono">registry/components/button/files/KuiButton.kt</code>, alongside <code className="font-mono">KuiButtonVariant.kt</code> and <code className="font-mono">KuiButtonSize.kt</code>. The excerpt below shows the signature, theme lookups, click handling, loading state, and <code className="font-mono">KuiButtonText</code>.
        </p>
        <CodeBlock code={buttonSource} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
