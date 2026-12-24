import { Link, createFileRoute } from "@tanstack/react-router";
import { Check, Copy } from "lucide-react";
import { Command } from "@/components/docs/command";
import { CopyButton, useCopy } from "@/components/docs/copy-button";
import { SiteFooter } from "@/components/site/site-footer";
import { pageMeta, site } from "@/lib/site";

const endpoint = `${site.url}/mcp`;

const linkClass = "rounded-sm text-foreground underline decoration-foreground/35 underline-offset-4 hover:decoration-current";
const heading = "text-3xl font-semibold tracking-[-0.035em] md:text-[2.75rem] md:leading-tight";
const sectionHeading = "text-xl font-semibold tracking-tight";
const clientHeading = "mt-8 text-base font-semibold";

const cursorConfig = `{
  "mcpServers": {
    "kui": {
      "url": "${endpoint}"
    }
  }
}`;

const vscodeConfig = `{
  "servers": {
    "kui": {
      "type": "http",
      "url": "${endpoint}"
    }
  }
}`;

const codexConfig = `[mcp_servers.kui]
url = "${endpoint}"`;

const prompt = `Search Kui for a button, add it to this Gradle project from the project root,
read kui.json for the package, and compile the app module.`;

const tools = [
  { name: "search_items", text: "Searches components, screens, and icons by name, title, or description." },
  { name: "list_components", text: "Lists components with their category, platforms, and install command." },
  { name: "get_item", text: "Returns one item's metadata, docs URL, dependencies, files, and example Kotlin." },
  { name: "search_icons", text: "Finds a Lucide icon by name, old name, or tag." },
  { name: "read_doc", text: "Reads the installation, CLI, theming, component, and assistant guides as Markdown." },
];

export const Route = createFileRoute("/mcp")({
  head: () =>
    pageMeta({
      title: `Connect to AI – ${site.name}`,
      description:
        "Connect Claude Code, Cursor, VS Code, Codex CLI, or another MCP client to Kui's hosted MCP server at https://kui.tszones.com/mcp. Search and add Kotlin and Jetpack Compose components.",
      path: "/mcp",
    }),
  component: ConnectToAi,
});

function Endpoint() {
  const [copied, copy] = useCopy(endpoint);
  return (
    <div className="not-prose flex items-center gap-2 rounded-xl border bg-code py-1.5 pr-2 pl-4 font-mono text-[13px]">
      <code tabIndex={0} className="fd-scroll-container flex-1 overflow-x-auto py-1 whitespace-pre">
        {endpoint}
      </code>
      <button
        type="button"
        onClick={copy}
        aria-label={copied ? "MCP endpoint copied" : "Copy MCP endpoint"}
        className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded-md px-2.5 font-sans text-sm text-muted-foreground transition-colors hover:bg-accent hover:text-foreground"
      >
        {copied ? <Check aria-hidden="true" className="size-4" /> : <Copy aria-hidden="true" className="size-4" />}
        {copied ? "Copied" : "Copy"}
      </button>
    </div>
  );
}

function Snippet({ title, value }: { title: string; value: string }) {
  return (
    <div className="not-prose my-4 overflow-hidden rounded-xl border bg-code">
      <div className="flex items-center justify-between gap-3 border-b py-1.5 pr-2 pl-4">
        <p className="font-mono text-xs text-muted-foreground">{title}</p>
        <CopyButton text={value} label="Copy snippet" className="size-7" />
      </div>
      <code tabIndex={0} className="fd-scroll-container block overflow-x-auto px-4 py-3 font-mono text-[13px] leading-5 whitespace-pre">
        {value}
      </code>
    </div>
  );
}

function ConnectToAi() {
  return (
    <>
      <main className="mx-auto w-full max-w-332 flex-1 px-4 pb-20 md:px-6 lg:px-10">
        <div className="max-w-3xl pt-10 pb-12 md:pt-14">
          <h1 className={heading}>Connect to AI</h1>
          <p className="mt-3 text-base leading-7 text-pretty text-muted-foreground">
            Kui has a hosted Model Context Protocol server. Point your assistant at the address below and it can search components, screens, and icons, read the docs, and return the exact{" "}
            <code>npx kui-kt@latest add</code> command to run.
          </p>
          <div className="mt-6">
            <Endpoint />
          </div>
          <p className="mt-3 text-sm leading-6 text-muted-foreground">
            Streamable HTTP, stateless, with read-only tools. No account or API key. See also <a href="/llms.txt" className={linkClass}>llms.txt</a>,{" "}
            <Link to="/docs/$" params={{ _splat: "assistants" }} className={linkClass}>
              Coding assistants
            </Link>
            , and{" "}
            <Link to="/docs/$" params={{ _splat: "shadcn-for-compose" }} className={linkClass}>
              shadcn for Kotlin and Compose Multiplatform
            </Link>
            .
          </p>
        </div>

        <div className="max-w-3xl space-y-14">
          <section>
            <h2 className={sectionHeading}>What the agent can do</h2>
            <p className="mt-3 text-base leading-7 text-pretty text-muted-foreground">
              The server exposes five read-only tools. They return registry names, install commands, documentation URLs, dependencies, and example Kotlin.
            </p>
            <dl className="mt-5 grid gap-x-10 gap-y-4 sm:grid-cols-2">
              {tools.map(({ name, text }) => (
                <div key={name}>
                  <dt className="font-mono text-sm">{name}</dt>
                  <dd className="mt-1 text-sm leading-6 text-pretty text-muted-foreground">{text}</dd>
                </div>
              ))}
            </dl>
            <p className="mt-6 text-sm leading-6 text-muted-foreground">
              Ask the assistant to check which components the project already has before adding one. Installs run from the Gradle project root with the returned command; then the assistant reads{" "}
              <code>kui.json</code> for the package name and compiles the affected module.
            </p>
            <Snippet title="Example prompt" value={prompt} />
          </section>

          <section>
            <h2 className={sectionHeading}>Or install the skill</h2>
            <p className="mt-3 text-base leading-7 text-pretty text-muted-foreground">
              An MCP client is not required. Kui also ships an Agent Skill with the same workflow: check the project first, find an item, install it from the Gradle project root, read{" "}
              <code>kui.json</code>, and compile. Install it in the project:
            </p>
            <Command>npx skills add tszones/kui</Command>
            <p className="mt-3 text-sm leading-6 text-muted-foreground">
              The skill lands in <code>.claude/skills/kui</code> for Claude Code and <code>.agents/skills/kui</code> for Cursor, Codex CLI, and other agents.{" "}
              <Link to="/docs/$" params={{ _splat: "assistants" }} className={linkClass}>
                Coding assistants
              </Link>{" "}
              has the manual copy step and a prompt to try.
            </p>
          </section>

          <section>
            <h2 className={sectionHeading}>Client setup</h2>
            <p className="mt-3 text-base leading-7 text-pretty text-muted-foreground">Choose your client. Each one uses the same URL.</p>

            <h3 className={clientHeading}>Claude Code</h3>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">Add the server from a terminal:</p>
            <Command>{`claude mcp add --transport http kui ${endpoint}`}</Command>

            <h3 className={clientHeading}>Cursor</h3>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">
              Project config in <code>.cursor/mcp.json</code>, or global config in <code>~/.cursor/mcp.json</code>:
            </p>
            <Snippet title=".cursor/mcp.json" value={cursorConfig} />

            <h3 className={clientHeading}>VS Code</h3>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">
              Project config in <code>.vscode/mcp.json</code>:
            </p>
            <Snippet title=".vscode/mcp.json" value={vscodeConfig} />

            <h3 className={clientHeading}>Codex CLI</h3>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">
              Add to <code>~/.codex/config.toml</code>:
            </p>
            <Snippet title="~/.codex/config.toml" value={codexConfig} />

            <h3 className={clientHeading}>Other clients</h3>
            <p className="mt-2 text-sm leading-6 text-muted-foreground">
              Add a Streamable HTTP MCP server named <code>kui</code> with the URL <code>{endpoint}</code>. No headers or authentication are needed.
            </p>
          </section>
        </div>
      </main>
      <SiteFooter />
    </>
  );
}
