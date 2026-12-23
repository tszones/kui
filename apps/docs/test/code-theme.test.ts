import { expect, test } from "bun:test";
import { readdirSync, readFileSync } from "node:fs";
import { resolve } from "node:path";
import { highlightHast } from "fumadocs-core/highlight";
import { toHtml } from "hast-util-to-html";
import { readTheme } from "../../../tooling/cli/src/theme";
import { codeThemes } from "../vite-plugins/code-theme";

const repoRoot = resolve(import.meta.dir, "../../..");
const docs = resolve(import.meta.dir, "../content/docs");
const themes = readTheme(readFileSync(resolve(repoRoot, "registry/theme/files/KuiThemeDefaults.kt"), "utf8"));

const files = (directory: string, extension: string) =>
  readdirSync(directory, { recursive: true, encoding: "utf8" }).filter((file) => file.endsWith(extension));

/** Every code block the site highlights: the fences of the pages, and the Kotlin it reads from files. */
const blocks: { lang: string; code: string }[] = [];
for (const file of files(docs, ".mdx")) {
  const page = readFileSync(resolve(docs, file), "utf8");
  for (const [, lang = "text", code] of page.matchAll(/^```(\w+)?[^\n]*\n([\s\S]*?)^```/gm)) blocks.push({ lang, code: code! });
}
for (const directory of ["registry", "examples/src"]) {
  for (const file of files(resolve(repoRoot, directory), ".kt")) {
    blocks.push({ lang: "kotlin", code: readFileSync(resolve(repoRoot, directory, file), "utf8") });
  }
}

const rgb = (hex: string) => [1, 3, 5].map((at) => parseInt(hex.slice(at, at + 2), 16)) as [number, number, number];
/** What `color-mix(in srgb, a p, b)` paints. */
const mix = (a: string, b: string, p: number) =>
  "#" + rgb(a).map((value, index) => Math.round(value * p + rgb(b)[index]! * (1 - p)).toString(16).padStart(2, "0")).join("");
const channel = (value: number) => {
  const s = value / 255;
  return s <= 0.04045 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4;
};
const luminance = (hex: string) => {
  const [r, g, b] = rgb(hex).map(channel) as [number, number, number];
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
};
/** WCAG's contrast ratio of two colors; text asks 4.5 of it. */
const contrast = (a: string, b: string) => {
  const [high, low] = [luminance(a), luminance(b)].sort((x, y) => y - x) as [number, number];
  return (high + 0.05) / (low + 0.05);
};

const hex = (value: string) => `#${value.toLowerCase()}`;
// The code surface is `--subtle` in `app.css`; a highlighted line adds 10% of the foreground, as Fumadocs does.
const surface = { light: mix(hex(themes.light.muted), hex(themes.light.background), 0.45), dark: mix(hex(themes.dark.card), hex(themes.dark.background), 0.6) };
const lines = { light: mix(hex(themes.light.foreground), surface.light, 0.1), dark: mix(hex(themes.dark.foreground), surface.dark, 0.1) };

test("code keeps a contrast of 4.5:1 on the code surface and on a highlighted line", async () => {
  const colors = { light: new Set<string>(), dark: new Set<string>() };
  for (const { lang, code } of blocks) {
    const html = toHtml(await highlightHast(code, { lang, themes: codeThemes, defaultColor: false }));
    for (const [, color] of html.matchAll(/--shiki-light:(#[0-9a-fA-F]{6})/g)) colors.light.add(color!.toLowerCase());
    for (const [, color] of html.matchAll(/--shiki-dark:(#[0-9a-fA-F]{6})/g)) colors.dark.add(color!.toLowerCase());
  }
  expect(blocks.length).toBeGreaterThan(200);
  expect(colors.light.size).toBeGreaterThan(5);
  expect(colors.dark.size).toBeGreaterThan(5);
  for (const mode of ["light", "dark"] as const) {
    const low = [...colors[mode]]
      .flatMap((color) => [surface[mode], lines[mode]].map((under) => [color, under, contrast(color, under)] as const))
      .filter(([, , ratio]) => ratio < 4.5)
      .map(([color, under, ratio]) => `${color} on ${under}: ${ratio.toFixed(2)}`);
    expect([mode, low]).toEqual([mode, []]);
  }
});
