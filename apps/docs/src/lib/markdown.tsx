import type { Item, Node, Separator } from "fumadocs-core/page-tree";
import { asMarkdown, renderToMarkdown } from "fumadocs-core/server";
import type { MDXComponents } from "mdx/types";
import { createElement, type FC } from "react";
import { mdxComponents } from "@/components/docs/mdx";
import { site } from "./site";
import { source } from "./source";

/**
 * The docs as Markdown: `/llms.txt`, `/llms-full.txt`, and `.md` after the URL of any page. The text comes from the same MDX
 * and the same components as the web page. A component says what it is in Markdown by calling `asMarkdown()`.
 */

function ComponentList() {
  asMarkdown();
  const pages = sortedPages().filter(({ slugs }) => slugs[0] === "components" && slugs.length > 1);
  return (
    <ul>
      {pages.map(({ url, data }) => (
        <li key={url}>
          <a href={url}>{data.title}</a>: {data.description}
        </li>
      ))}
    </ul>
  );
}

const components: MDXComponents = { ...mdxComponents, ComponentGrid: ComponentList };

/** Matches code, which stays as it is, or the start of a link to this site. */
const CODE_OR_LINK = /^(`{3,})[\s\S]*?^\1$|`[^`\n]+`|\]\((\/[^)#\s]*)/gm;

/** Links lead to the Markdown version of other pages, and work outside the site. */
const absoluteLinks = (text: string) =>
  text.replace(CODE_OR_LINK, (match, _fence, path?: string) =>
    path === undefined ? match : `](${site.url}${path}${source.getPageByUrl(path) ? ".md" : ""}`,
  );

type Page = ReturnType<typeof source.getPages>[number];

/** Text that only the page shows to screen readers is plain text in Markdown. */
const SCREEN_READER_ONLY = /<span className="sr-only">([^<]*)<\/span>/g;

async function renderPage(page: Page): Promise<string> {
  const { _exports } = (await page.data.load()) as unknown as { _exports: { _markdown: FC<{ components: MDXComponents }> } };
  const body = (await renderToMarkdown(createElement(_exports._markdown, { components }))).replace(SCREEN_READER_ONLY, "$1");
  // A component that does not call `asMarkdown()` is left as a tag, which would mean text that only the web page has.
  const tag = body.replace(CODE_OR_LINK, "").match(/<[A-Z]\w*/)?.[0];
  if (tag) throw new Error(`${page.url} has no Markdown version: ${tag}> does not call asMarkdown()`);
  const { title, heading, description } = page.data;
  return `# ${heading ?? title}\n\n${description}\n\nURL: ${site.url}${page.url}\n\n${absoluteLinks(body)}\n`;
}

/** The pages in the order of the sidebar, and the headings between them. */
const sidebar = (nodes: Node[]): (Item | Separator)[] =>
  nodes.flatMap((node) => (node.type === "folder" ? [...(node.index ? [node.index] : []), ...sidebar(node.children)] : [node]));

const sortedPages = (): Page[] =>
  sidebar(source.getPageTree().children).flatMap((node) => (node.type === "page" ? [source.getPageByUrl(node.url)!] : []));

/** `/llms.txt`: what the site is and where everything is, in the form that https://llmstxt.org describes. */
function renderIndex(): string {
  const lines = sidebar(source.getPageTree().children).map((node) => {
    if (node.type === "separator") return `\n## ${node.name}\n`;
    const { title, heading, description } = source.getPageByUrl(node.url)!.data;
    return `- [${heading ?? title}](${site.url}${node.url}.md): ${description}`;
  });
  const skill = [
    "",
    "## Agent skill",
    "",
    `Kui ships an Agent Skill at ${site.repo}/tree/main/skills/kui: SKILL.md and reference.md. Install it with npx skills add tszones/kui, or copy the skills/kui folder into .claude/skills/kui or .agents/skills/kui.`,
    `- [Coding assistants](${site.url}/docs/assistants.md): install the Kui skill, connect the MCP server, and copy a prompt.`,
    `- [shadcn for Kotlin, Jetpack Compose, and Compose Multiplatform](${site.url}/docs/shadcn-for-compose.md): the shadcn/ui copy-in model in Kotlin, the concept mapping, and what differs from shadcn/ui.`,
  ].join("\n");
  const mcp = [
    "",
    "## MCP",
    "",
    `Kui hosts an MCP server at ${site.url}/mcp (Streamable HTTP, stateless, no account or API key). Tools: search_items, list_components, get_item, search_icons, and read_doc.`,
    `- [Connect to AI](${site.url}/mcp): Client setup for Claude Code, Cursor, VS Code, Codex CLI, and other MCP clients.`,
    "",
  ].join("\n");
  return `# ${site.name}\n\n> ${site.description}\n\nAll pages below in one file: ${site.url}/llms-full.txt\n${lines.join("\n")}\n${skill}\n${mcp}`;
}

async function renderAll(): Promise<string> {
  return (await Promise.all(sortedPages().map(renderPage))).join("\n");
}

/** The text at `/llms.txt`, `/llms-full.txt`, or `/docs/….md`. */
export async function serveMarkdown(path: string): Promise<Response | undefined> {
  const page = path.endsWith(".md") ? source.getPageByUrl(path.slice(0, -3)) : undefined;
  const text = page ? await renderPage(page) : path === "/llms.txt" ? renderIndex() : path === "/llms-full.txt" ? await renderAll() : undefined;
  return text === undefined ? undefined : new Response(text, { headers: { "content-type": `text/${page ? "markdown" : "plain"}; charset=utf-8` } });
}
