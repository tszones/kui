import { fileURLToPath, URL } from "node:url";
import { cloudflare } from "@cloudflare/vite-plugin";
import tailwindcss from "@tailwindcss/vite";
import { tanstackStart } from "@tanstack/react-start/plugin/vite";
import viteReact from "@vitejs/plugin-react";
import { rehypeCodeDefaultOptions } from "fumadocs-core/mdx-plugins/rehype-code";
import { fumadocsMdx } from "fumadocs-mdx/vite";
import { defineConfig } from "vite";
import { markdownPaths } from "./vite-plugins/markdown-paths";
import { codeThemes } from "./vite-plugins/code-theme";
import { foldedAsHtml, foldImports } from "./vite-plugins/fold-imports";
import { kuiIcons } from "./vite-plugins/icons";
import { kuiExamples } from "./vite-plugins/examples";
import { kuiMcpData } from "./vite-plugins/mcp-data";
import { kuiRegistry } from "./vite-plugins/registry-plugin";

const repoRoot = fileURLToPath(new URL("../..", import.meta.url));
const examples = kuiExamples(repoRoot);
const docsDir = fileURLToPath(new URL("./content/docs", import.meta.url));
const registryDir = fileURLToPath(new URL("../../registry", import.meta.url));

export default defineConfig({
  resolve: {
    alias: {
      "@": fileURLToPath(new URL("./src", import.meta.url)),
      "@registry": registryDir,
      "@examples": fileURLToPath(new URL("../../examples/build/web", import.meta.url)),
    },
  },
  plugins: [
    kuiRegistry(registryDir),
    kuiMcpData(repoRoot),
    kuiIcons(),
    examples.plugin,
    fumadocsMdx({
      globalOptions: {
        mdxOptions: {
          remarkPlugins: [examples.remark],
          rehypeCodeOptions: { themes: codeThemes, transformers: [...(rehypeCodeDefaultOptions.transformers ?? []), foldImports, foldedAsHtml] },
          // Index what readers see. The default also indexes component tags such as `<Installation>`.
          remarkStructureOptions: { types: ["heading", "paragraph", "blockquote", "table"] },
        },
      },
    }),
    tailwindcss(),
    tanstackStart({
      srcDirectory: "src",
      router: { quoteStyle: "single", semicolons: true },
      start: { entry: "./start.tsx" },
      server: { entry: "./server.ts" },
      // Only the search index, the sitemap, and the Markdown version of the docs are prerendered. Pages stay server-rendered so
      // their URLs keep no trailing slash.
      pages: ["/search.json", "/sitemap.xml", ...markdownPaths(docsDir)].map((path) => ({ path })),
      prerender: { enabled: true, crawlLinks: false, autoStaticPathsDiscovery: false },
    }),
    viteReact(),
    cloudflare({
      inspectorPort: false,
      viteEnvironment: { name: "ssr" },
    }),
  ],
  server: {
    port: 4317,
    host: "127.0.0.1",
    fs: { allow: [repoRoot] },
  },
  preview: {
    port: 4317,
    host: "127.0.0.1",
  },
});
