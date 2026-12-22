import { expect, test } from "bun:test";
import { readdirSync, readFileSync } from "node:fs";
import { basename, resolve } from "node:path";
import { usageCode, usageDirectories } from "../vite-plugins/examples";

const repoRoot = resolve(import.meta.dir, "../../..");
const pages = resolve(import.meta.dir, "../content/docs/components");

const withoutImports = (code: string) =>
  code
    .split("\n")
    .filter((line) => !line.startsWith("import "))
    .join("\n")
    .trim();

/** The code blocks under "Usage", without their imports. */
function usageOf(page: string) {
  const text = readFileSync(resolve(pages, page), "utf8").replaceAll("\r\n", "\n");
  const usage = text.split(/^## /m).find((section) => section.startsWith("Usage\n")) ?? "";
  const written = [...usage.matchAll(/^```kotlin.*\n([^]*?)^```/gm)].map((match) => match[1]!);
  const compiled = [...usage.matchAll(/<ComponentUsage name="(\w+)" \/>/g)].map((match) => usageCode(repoRoot, match[1]!).code);
  return [...compiled, ...written].map(withoutImports).filter((code) => code !== "");
}

test("Usage on every component page has code, not only imports", () => {
  const without = readdirSync(pages).filter((page) => page.endsWith(".mdx") && page !== "index.mdx" && usageOf(page).length === 0);
  expect(without).toEqual([]);
});

test("the code of Usage is short", () => {
  const usages = usageDirectories(repoRoot).flatMap((directory) => readdirSync(directory));
  const long = usages.filter((file) => withoutImports(usageCode(repoRoot, basename(file, ".kt")).code).split("\n").length > 15);
  expect(long).toEqual([]);
});
