import handler from "@tanstack/react-start/server-entry";
import { isMarkdownPreferred } from "fumadocs-core/negotiation";
import mcpData from "virtual:kui-mcp-data";
import { serveMarkdown } from "@/lib/markdown";
import { handleMcpRequest } from "@/lib/mcp";
import { registryRootRedirect } from "@/lib/registry-root";

export default {
  async fetch(request: Request) {
    // Existing registry files are static assets and never get here.
    const { pathname } = new URL(request.url);
    const registryRoot = registryRootRedirect(pathname);
    if (registryRoot) return registryRoot;
    if (pathname.startsWith("/r/")) {
      return Response.json({ error: "Not found" }, { status: 404, headers: { "access-control-allow-origin": "*", "cache-control": "no-store" } });
    }
    try {
      // The hosted MCP server at `/mcp`. A browser GET falls through to the Connect to AI page at the same address.
      if (pathname === "/mcp" || pathname === "/mcp/") {
        const mcp = await handleMcpRequest(request, {
          data: mcpData,
          readDoc: async (path) => (await serveMarkdown(path))?.text(),
        });
        if (mcp) return mcp;
      }
      // `/docs/button.md` and `/llms.txt` are files made by the build, which asks for them here. The same text answers a request
      // for a page by a program that prefers Markdown, as the page readers of coding assistants do.
      if (request.method === "GET" || request.method === "HEAD") {
        const page = isMarkdownPreferred(request, { markdownMediaTypes: ["text/markdown"] });
        const markdown = await serveMarkdown(page ? (pathname === "/" ? "/llms.txt" : `${pathname.replace(/\/$/, "")}.md`) : pathname);
        if (markdown) {
          markdown.headers.set("vary", "Accept");
          return markdown;
        }
      }
      return await handler.fetch(request);
    } catch (error) {
      console.error("[kui-docs]", error);
      return new Response("Internal Server Error", {
        status: 500,
        headers: { "content-type": "text/plain; charset=utf-8" },
      });
    }
  },
};
