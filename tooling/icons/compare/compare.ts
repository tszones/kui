#!/usr/bin/env bun
// Draws every icon with Compose and with Chromium, and compares the pixels.
//
//   bun tooling/icons/compare/compare.ts <path to chrome or chrome-headless-shell> [gradle options]
//
// Pictures, a table with the difference of every icon, and a sheet of the worst ones go to build/result.

import { mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import { pathToFileURL } from "node:url";
import { buildIcons } from "../build";

const [browser, ...gradleOptions] = process.argv.slice(2);
if (!browser) throw new Error("Usage: bun tooling/icons/compare/compare.ts <path to chrome> [gradle options]");

const root = import.meta.dir;
const result = resolve(root, "build/result");
const sources = resolve(root, "build/icons/dev/kui/components/icon");
const columns = 48;
/**
 * The sizes to draw, and the share of the ink that may be somewhere else before an icon counts as wrong.
 *
 * 96 is large enough to judge the shape: moving any icon by one unit of its grid changes at least
 * 10%. At 16 and 24 a curve is mostly edge pixels, and the two renderers round those differently:
 * measured against the 96 pixel picture made smaller, both are about 3% off, and up to 11%. The
 * limit at 24 is still low enough to notice every icon that does not flip.
 */
const limits: Record<number, number> = { 16: 0.15, 24: 0.115, 96: 0.03 };
const sizes = Object.keys(limits).map(Number);

const { icons, version } = buildIcons();
for (const directory of [result, sources]) {
  rmSync(directory, { recursive: true, force: true });
  mkdirSync(directory, { recursive: true });
}
for (const { item } of icons) writeFileSync(resolve(sources, item.files[0]!.path.replace("icon/", "")), item.files[0]!.content);

// One function with every icon would be larger than the JVM allows.
const chunks: string[] = [];
for (let i = 0; i < icons.length; i += 400) {
  const lines = icons.slice(i, i + 400).map(({ name, property }) => `    ${JSON.stringify(name)} to { KuiIcons.${property} },`);
  chunks.push(`private fun icons${chunks.length}() = listOf<Pair<String, () -> ImageVector>>(\n${lines.join("\n")}\n)`);
}
writeFileSync(
  resolve(root, "build/icons/All.kt"),
  ["import androidx.compose.ui.graphics.vector.ImageVector", "import dev.kui.components.icon.*", "", ...chunks,
    `fun allIcons() = ${chunks.map((_, index) => `icons${index}()`).join(" + ")}`, ""].join("\n"),
);

function run(command: string[]): void {
  const { exitCode } = Bun.spawnSync(command, { cwd: root, stdout: "inherit", stderr: "inherit" });
  if (exitCode !== 0) throw new Error(`${command[0]} exited with ${exitCode}`);
}

function screenshot(name: string, html: string, width: number, height: number): void {
  const page = resolve(result, `${name}.html`);
  writeFileSync(page, html);
  run([browser!, "--headless", "--no-sandbox", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
    `--window-size=${width},${height}`, `--screenshot=${resolve(result, `${name}.png`)}`, pathToFileURL(page).href]);
}

const rows = Math.ceil(icons.length / columns);
for (const size of sizes) {
  for (const direction of ["ltr", "rtl"]) {
    if (direction === "rtl" && size !== 24) continue;
    const cells = icons.map(({ svg, mirrored }) =>
      svg.replace("<svg ", direction === "rtl" && mirrored ? '<svg style="transform:scaleX(-1)" ' : "<svg "));
    screenshot(
      `browser-${size}-${direction}`,
      `<!doctype html><style>body{margin:0;display:grid;grid-template-columns:repeat(${columns},${size}px);background:#fff;color:#000}svg{display:block;width:${size}px;height:${size}px}</style>${cells.join("")}`,
      columns * size,
      rows * size,
    );
  }
}

const gradle = resolve(root, "../../..", process.platform === "win32" ? "gradlew.bat" : "gradlew");
run([gradle, "-p", root, ...gradleOptions, "run", `-Presult=${result}`, `-Pcolumns=${columns}`]);

type Row = { size: number; direction: string; name: string; largest: number; share: number };
const table: Row[] = readFileSync(resolve(result, "report.tsv"), "utf8").trim().split("\n").map((line) => {
  const [size, direction, name, largest, share] = line.split("\t");
  return { size: Number(size), direction: direction!, name: name!, largest: Number(largest), share: Number(share) };
});
console.log(`Lucide ${version}, ${icons.length} icons`);
for (const key of new Set(table.map(({ size, direction }) => `${size} ${direction}`))) {
  const group = table.filter(({ size, direction }) => `${size} ${direction}` === key).sort((a, b) => b.share - a.share);
  const limit = limits[group[0]!.size]!;
  const over = group.filter(({ share }) => share > limit);
  const percent = (value: number) => `${(value * 100).toFixed(2)}%`;
  console.log(
    `${key}: median ${percent(group[group.length >> 1]!.share)}, worst ${percent(group[0]!.share)} (${group[0]!.name}), ` +
      `largest difference of one pixel ${Math.max(...group.map(({ largest }) => largest))} of 255, ${over.length} over ${percent(limit)}` +
      (over.length > 0 ? `: ${over.slice(0, 40).map(({ name, share }) => `${name} ${percent(share)}`).join(", ")}` : ""),
  );
}

// The worst ones side by side: browser, Compose, and the difference, four times as bright. Small sizes are enlarged.
const cards = [96, 24, 16].flatMap((size) => {
  const zoom = 96 / size;
  const worst = table.filter((row) => row.size === size && row.direction === "ltr").sort((a, b) => b.share - a.share).slice(0, 12);
  return worst.map(({ name, share }) => {
    const index = icons.findIndex((icon) => icon.name === name);
    const place = `${-(index % columns) * 96}px ${-Math.floor(index / columns) * 96}px/${columns * size * zoom}px auto`;
    const picture = (drawnBy: string) => `url(${drawnBy}-${size}-ltr.png) ${place}`;
    return (
      `<div><p>${name}, ${size} px, ${(share * 100).toFixed(1)}%</p><i style="background:${picture("browser")}"></i><i style="background:${picture("compose")}"></i>` +
      `<i style="background:${picture("browser")},${picture("compose")};background-blend-mode:difference;filter:brightness(4)"></i></div>`
    );
  });
});
screenshot(
  "worst",
  `<!doctype html><style>body{margin:16px;font:12px system-ui;display:grid;grid-template-columns:repeat(4,1fr);gap:16px;background:#fff}i{display:inline-block;width:96px;height:96px;outline:1px solid #ddd;margin-right:4px;image-rendering:pixelated}p{margin:4px 0}</style>${cards.join("")}`,
  1300,
  1250,
);
if (table.some(({ size, share }) => share > limits[size]!)) process.exitCode = 1;
