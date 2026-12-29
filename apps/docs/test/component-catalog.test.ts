import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { markdownPaths } from "../vite-plugins/markdown-paths";
import { buildMcpData } from "../vite-plugins/mcp-data";

const root = resolve(import.meta.dir, "../../..");
const read = (path: string) => readFileSync(resolve(root, path), "utf8");
const { items, docs } = buildMcpData(root);
const components = items.filter((item) => item.type === "component");

test("component counts and the assistant reference follow the installable registry", () => {
  for (const path of [
    "README.md",
    "skills/kui/reference.md",
    "apps/docs/content/docs/index.mdx",
    "apps/docs/content/docs/faq.mdx",
    "apps/docs/content/docs/compose-without-material.mdx",
    "apps/docs/content/docs/material-3-alternatives.mdx",
  ]) {
    const text = read(path);
    const kui = path.endsWith("material-3-alternatives.mdx") ? text.split("\n").find((line) => line.startsWith("| Kui |")) : text;
    expect(kui, path).toMatch(new RegExp(`\\b${components.length} components\\b`));
  }

  const table = read("skills/kui/reference.md").split("## Components by category")[1]!.split("## Screens")[0]!;
  const names = [...table.matchAll(/^\| [^|]+ \| ([^|(]+)/gm)].flatMap((row) =>
    [...row[1]!.matchAll(/`([\w-]+)`/g)].map((match) => match[1]!),
  );
  expect(names.sort()).toEqual(components.map(({ name }) => name).sort());
});

test("Carousel and native Aspect Ratio both have Markdown, but only Carousel installs", () => {
  const markdown = markdownPaths(resolve(root, "apps/docs/content/docs"));
  for (const slug of ["carousel", "aspect-ratio"]) {
    expect(docs).toContain(`/docs/components/${slug}`);
    expect(markdown).toContain(`/docs/components/${slug}.md`);
  }
  expect(components.find(({ name }) => name === "carousel")).toMatchObject({
    docsUrl: "https://kui.tszones.com/docs/components/carousel.md",
    registryDependencies: ["theme"],
  });
  expect(items.some(({ name }) => name === "aspect-ratio")).toBe(false);
});
