import { fileURLToPath, URL } from "node:url";
import { cloudflare } from "@cloudflare/vite-plugin";
import tailwindcss from "@tailwindcss/vite";
import { tanstackStart } from "@tanstack/react-start/plugin/vite";
import viteReact from "@vitejs/plugin-react";
import { fumadocsMdx } from "fumadocs-mdx/vite";
import { defineConfig } from "vite";
import { codeThemes } from "./vite-plugins/code-theme";
import { kuiIcons } from "./vite-plugins/icons";
import { kuiExamples } from "./vite-plugins/examples";
import { kuiRegistry } from "./vite-plugins/registry-plugin";

const repoRoot = fileURLToPath(new URL("../..", import.meta.url));
const examples = kuiExamples(repoRoot);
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
    kuiIcons(),
    examples.plugin,
    fumadocsMdx({
      globalOptions: {
        mdxOptions: {
          remarkPlugins: [examples.remark],
          rehypeCodeOptions: { themes: codeThemes },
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
      // Only the search index and the sitemap are prerendered. Pages stay server-rendered so their URLs keep no trailing slash.
      pages: [{ path: "/search.json" }, { path: "/sitemap.xml" }],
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
