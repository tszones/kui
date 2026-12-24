import { Tabs } from "@base-ui/react/tabs";
import { Link } from "@tanstack/react-router";
import { ArrowRight, Check, Copy, Terminal } from "lucide-react";
import { useState } from "react";
import { useCopy } from "@/components/docs/copy-button";
import { mcpClients } from "@/lib/mcp-clients";

function CopySetup({ value }: { value: string }) {
  const [copied, copy] = useCopy(value, "copy-code");
  const [failed, setFailed] = useState(false);
  return (
    <button
      type="button"
      onClick={async () => {
        try {
          await copy();
          setFailed(false);
        } catch {
          setFailed(true);
        }
      }}
      aria-label={copied ? "Copied setup" : "Copy setup"}
      className="inline-flex h-9 shrink-0 items-center gap-2 rounded-md border bg-background px-3 text-xs font-medium transition-colors hover:bg-accent"
    >
      {copied ? <Check aria-hidden="true" className="size-3.5" /> : <Copy aria-hidden="true" className="size-3.5" />}
      <span aria-live="polite">{copied ? "Copied" : failed ? "Select code to copy" : "Copy"}</span>
    </button>
  );
}

function AgentDemo() {
  return (
    <figure className="flex min-w-0 flex-col overflow-hidden rounded-xl border bg-subtle">
      <figcaption className="flex flex-wrap items-center gap-x-3 gap-y-1 border-b px-4 py-3 text-xs md:px-5">
        <Terminal aria-hidden="true" className="size-3.5 text-muted-foreground" />
        <span className="font-medium">Claude Code</span>
        <span className="font-mono text-muted-foreground">~/my-app</span>
        <span className="ml-auto text-muted-foreground">Example conversation</span>
      </figcaption>
      <div className="flex flex-1 flex-col gap-5 p-4 font-mono text-xs leading-6 md:p-5 md:text-[13px]">
        <p className="flex gap-3">
          <span aria-hidden="true" className="text-muted-foreground">›</span>
          <span>Build a settings page with switches and a save button.</span>
        </p>
        <div className="space-y-2 border-l pl-4 text-muted-foreground">
          <p><span className="text-foreground">search_items</span>(query: <span className="kui-code-string">"switch"</span>)</p>
          <p><span className="text-foreground">get_item</span>(name: <span className="kui-code-string">"switch"</span>)</p>
        </div>
        <p className="flex gap-3">
          <span aria-hidden="true" className="text-muted-foreground">$</span>
          <code className="min-w-0 break-words">npx kui-kt@latest add switch label button</code>
        </p>
        <p className="text-muted-foreground">Read kui.json, then compile the app module.</p>
      </div>
      <p className="border-t px-4 py-3 text-xs text-muted-foreground md:px-5">The agent finds the components. The CLI adds the Kotlin source.</p>
    </figure>
  );
}

export function Connect() {
  return (
    <section id="connect" aria-labelledby="connect-heading" className="mx-auto w-full max-w-332 px-4 pt-16 md:px-6 md:pt-24 lg:px-10">
      <div className="mb-7 flex flex-col gap-4 md:mb-8 lg:flex-row lg:items-end lg:justify-between">
        <div className="max-w-2xl">
          <h2 id="connect-heading" className="text-3xl leading-tight font-semibold tracking-[-0.035em] text-balance md:text-[2.5rem]">In the AI agent you already use</h2>
          <p className="mt-3 text-base leading-7 text-pretty text-muted-foreground">Connect Kui with MCP. Your agent finds the right Compose components and gets the command to add them to your app.</p>
        </div>
        <Link to="/mcp" className="inline-flex w-fit shrink-0 items-center gap-2 rounded-sm py-1 text-sm font-medium hover:underline underline-offset-4">
          Full setup guide <ArrowRight aria-hidden="true" className="size-4" />
        </Link>
      </div>

      <Tabs.Root defaultValue="claude-code">
        <Tabs.List aria-label="AI client" className="grid grid-cols-2 gap-1 rounded-xl border bg-subtle p-1 sm:grid-cols-5">
          {mcpClients.map(({ id, name, summary }) => (
            <Tabs.Tab
              key={id}
              value={id}
              className="flex min-w-0 flex-col items-start gap-1 rounded-lg border border-transparent px-3 py-3 text-left text-muted-foreground transition-colors hover:text-foreground data-active:border-border data-active:bg-background data-active:text-foreground max-sm:last:col-span-2 md:px-4 md:py-4"
            >
              <span className="text-sm font-medium">{name}</span>
              <span className="text-xs leading-5 text-muted-foreground">{summary}</span>
            </Tabs.Tab>
          ))}
        </Tabs.List>
        <div className="mt-5 grid items-stretch gap-5 lg:grid-cols-2 lg:gap-6">
          <div className="min-w-0">
            {mcpClients.map(({ id, name, file, instruction, config }) => (
              <Tabs.Panel key={id} value={id} className="flex h-full flex-col outline-offset-4 [&[inert]]:hidden">
                <h3 className="mt-1 text-base font-medium">Connect {id === "other" ? "your client" : name}</h3>
                <p className="mt-2 min-h-12 text-sm leading-6 text-muted-foreground">{instruction}</p>
                <div className="mt-4 flex min-h-37 flex-1 flex-col overflow-hidden rounded-xl border">
                  <div className="flex items-center justify-between gap-3 border-b px-4 py-2">
                    <p className="min-w-0 break-all font-mono text-xs text-muted-foreground">{file}</p>
                    <CopySetup value={config} />
                  </div>
                  <pre tabIndex={0} aria-label={`${name} setup`} className="flex-1 p-4 font-mono text-xs leading-6 whitespace-pre-wrap break-words md:text-[13px]"><code>{config}</code></pre>
                </div>
              </Tabs.Panel>
            ))}
          </div>
          <AgentDemo />
        </div>
      </Tabs.Root>
      <div className="mt-5 flex flex-wrap items-center justify-between gap-x-6 gap-y-2 text-xs leading-6 text-muted-foreground">
        <p>Free and MIT licensed. No account or API key.</p>
        <a href="/llms.txt" className="rounded-sm hover:text-foreground hover:underline underline-offset-4">Docs for your agent · llms.txt <span aria-hidden="true">→</span></a>
      </div>
    </section>
  );
}
