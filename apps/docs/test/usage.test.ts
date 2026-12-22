import { expect, test } from "bun:test";
import { readdirSync, readFileSync } from "node:fs";
import { basename, relative, resolve } from "node:path";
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

/** As many fit next to the sidebar and the contents on a screen of 1440 pixels. */
const WIDTH = 76;

test("no line of code on a component page has to be scrolled sideways", () => {
  const wide: string[] = [];
  const check = (path: string, isShown: (line: string) => boolean) =>
    readFileSync(path, "utf8")
      .split(/\r?\n/)
      .forEach((line, index) => {
        if (isShown(line) && line.length > WIDTH) wide.push(`${relative(repoRoot, path)}:${index + 1} has ${line.length} characters, and ${WIDTH} fit`);
      });

  for (const page of readdirSync(pages).filter((file) => file.endsWith(".mdx"))) {
    let inKotlin = false;
    check(resolve(pages, page), (line) => {
      if (line.startsWith("```")) inKotlin = line.startsWith("```kotlin");
      return inKotlin;
    });
  }
  for (const directory of usageDirectories(repoRoot)) {
    // Its imports are folded.
    for (const file of readdirSync(directory)) check(resolve(directory, file), (line) => !line.startsWith("import "));
  }
  expect(wide).toEqual([]);
});

test("the code of Usage is short", () => {
  const usages = usageDirectories(repoRoot).flatMap((directory) => readdirSync(directory));
  const long = usages.filter((file) => withoutImports(usageCode(repoRoot, basename(file, ".kt")).code).split("\n").length > 20);
  expect(long).toEqual([]);
});
