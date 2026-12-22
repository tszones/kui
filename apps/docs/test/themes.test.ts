import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { highlightHast } from "fumadocs-core/highlight";
import { toHtml } from "hast-util-to-html";
import { highlightedAs } from "../src/components/themes/themes";
import { codeThemes } from "../vite-plugins/code-theme";
import { foldImports } from "../vite-plugins/fold-imports";
import { parseThemeName, themeFile, type Themes } from "../../../tooling/cli/src/theme";

const registry = resolve(import.meta.dir, "../../../registry/theme");
const original = readFileSync(resolve(registry, "files/KuiThemeDefaults.kt"), "utf8");
const themes = JSON.parse(readFileSync(resolve(registry, "themes.json"), "utf8")) as Themes;

/** The text that a reader sees. */
const textOf = (html: string) =>
  html.replace(/<[^>]+>/g, "").replace(/&#x([0-9a-f]+);/gi, (_, code: string) => String.fromCodePoint(parseInt(code, 16))).replaceAll("&lt;", "<").replaceAll("&gt;", ">").replaceAll("&quot;", '"').replaceAll("&amp;", "&");

test("the theme page shows the same code as it copies", async () => {
  const code = original.trimEnd();
  const source = { code, html: toHtml(await highlightHast(code, { lang: "kotlin", themes: codeThemes, defaultColor: false, transformers: [foldImports] })) };
  for (const name of ["neutral", "cool", "warm-orange-round", "7c3aed-square-compact", "cool-green-sharp-touch"]) {
    const copied = themeFile(original, parseThemeName(name, themes), themes);
    expect(textOf(highlightedAs(source, copied).html)).toBe(copied.trimEnd());
  }
});
