import { createFileRoute } from "@tanstack/react-router";
import { CodeBlock } from "@/components/code-block";
import { DocPage, DocSection } from "@/components/doc-page";
import { IconButtonPreview } from "@/components/icon-button-preview";
import { iconButtonSource, iconButtonUsage } from "@/content/samples";

export const Route = createFileRoute("/docs/components/icon-button")({
  head: () => ({
    meta: [
      { title: "IconButton · Kotlin UI" },
      { name: "description", content: "Square icon button with content slot, accessibility description, variants, sizes, disabled and loading states." },
    ],
  }),
  component: IconButtonPage,
});

const toc = [
  { id: "preview", label: "Preview" },
  { id: "installation", label: "Installation" },
  { id: "usage", label: "Usage" },
  { id: "api", label: "API" },
  { id: "source", label: "Source" },
];

const rows = [
  ["contentDescription", "String", "—", "Required accessibility description announced for the button."],
  ["onClick", "() -> Unit", "—", "Invoked when the control is activated."],
  ["modifier", "Modifier", "Modifier", "Compose modifier."],
  ["variant", "KuiIconButtonVariant", "Default", "Default, Secondary, Outline, Ghost, Destructive."],
  ["size", "KuiIconButtonSize", "Medium", "Small (32dp), Medium (36dp), Large (40dp)."],
  ["enabled", "Boolean", "true", "When false, input is ignored."],
  ["loading", "Boolean", "false", "Busy state. Ignores clicks, draws a spinner, and sets stateDescription to Loading."],
  ["content", "@Composable () -> Unit", "—", "Icon content. No icon library is bundled; read LocalKuiIconButtonContentColor to follow the variant."],
];

function IconButtonPage() {
  return (
    <DocPage
      title="IconButton"
      description="Square button for a single icon. The preview is React, using the Neutral tokens. The Kotlin KuiIconButton in registry/components/icon-button is implemented with Compose Foundation and covered by JVM tests."
      toc={toc}
    >
      <DocSection id="preview" title="Preview">
        <IconButtonPreview />
      </DocSection>
      <DocSection id="installation" title="Installation">
        <p>
          Run <code className="font-mono">kui init</code> in your project first, then add the icon button from your project directory:
        </p>
        <CodeBlock code={"bun /path/to/kotlin-ui/tooling/cli/src/index.ts add icon-button\n"} language="bash" />
        <p>
          <code className="font-mono">icon-button</code> declares a registry dependency on <code className="font-mono">theme</code>. The CLI installs the theme files first and then the icon button files. Existing files with different content are left untouched and reported as conflicts with a non-zero exit; <code className="font-mono">--dry-run</code> previews the copy.
        </p>
      </DocSection>
      <DocSection id="usage" title="Usage">
        <CodeBlock code={iconButtonUsage} language="kotlin" />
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
          Distribution files <code className="font-mono">registry/components/icon-button/files/KuiIconButton.kt</code>, <code className="font-mono">KuiIconButtonVariant.kt</code>, and <code className="font-mono">KuiIconButtonSize.kt</code>. The excerpt below shows the signature, theme lookups, size mapping, click handling, accessibility semantics, and loading state.
        </p>
        <CodeBlock code={iconButtonSource} language="kotlin" />
      </DocSection>
    </DocPage>
  );
}
