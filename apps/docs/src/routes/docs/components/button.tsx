import { createFileRoute } from "@tanstack/react-router";
import { ButtonPreview } from "@/components/button-preview";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { buttonSource, buttonUsage } from "@/content/samples";

export const Route = createFileRoute("/docs/components/button")({
  head: () => ({
    meta: [
      { title: "Button · Kotlin UI" },
      { name: "description", content: "Neutral button variants, sizes, disabled, and loading. Kotlin source is still a scaffold." },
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
  ["size", "KuiButtonSize", "Medium", "Small, Medium, Large. Icon is reserved and not shown here."],
  ["enabled", "Boolean", "true", "When false, input is ignored."],
  ["loading", "Boolean", "false", "Busy state. The scaffold does not draw a spinner."],
  ["content", "@Composable () -> Unit", "—", "Label or custom content."],
];

function ButtonPage() {
  return (
    <DocPage
      title="Button"
      description="Displays a button that triggers an action. The preview is React, using the Neutral tokens. The Kotlin function is the API scaffold in registry/components/button."
      toc={toc}
    >
      <DocSection id="preview" title="Preview">
        <ButtonPreview showLink />
      </DocSection>
      <DocSection id="installation" title="Installation">
        <p>Not an install. This prints the registry plan and exits without copying files.</p>
        <CodeBlock code={"bun tooling/cli/src/index.ts add button\n"} language="bash" />
        <p>
          <code className="font-mono">button</code> declares a registry dependency on <code className="font-mono">theme</code>. A finished CLI would install those theme files first.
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
          Distribution file <code className="font-mono">registry/components/button/files/KuiButton.kt</code>. The body calls <code className="font-mono">content()</code> and nothing else.
        </p>
        <CodeBlock code={buttonSource} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
