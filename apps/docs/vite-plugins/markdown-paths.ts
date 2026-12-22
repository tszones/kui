import { readdirSync } from "node:fs";

/** The Markdown files the build writes: the two for the whole site, and one for every page. */
export function markdownPaths(docsDir: string): string[] {
  const pages = readdirSync(docsDir, { recursive: true, encoding: "utf8" })
    .filter((file) => file.endsWith(".mdx"))
    .map((file) => `/docs/${file.replaceAll("\\", "/")}`.replace(/(\/index)?\.mdx$/, ".md"));
  return ["/llms.txt", "/llms-full.txt", ...pages.sort()];
}
