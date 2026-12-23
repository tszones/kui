import { expect, test } from "bun:test";
import { readdirSync, readFileSync } from "node:fs";
import { resolve } from "node:path";

const docs = resolve(import.meta.dir, "../content/docs");

/** The header row of every table in the docs, with the line it starts on. */
function tableHeaders(file: string): { line: number; cells: string[] }[] {
  const lines = readFileSync(file, "utf8").split("\n");
  const headers: { line: number; cells: string[] }[] = [];
  for (let i = 0; i + 1 < lines.length; i++) {
    const header = lines[i]!;
    if (!header.startsWith("|") || !/^\|(\s*---\s*\|)+/.test(lines[i + 1]!)) continue;
    const cells = header
      .slice(1, header.endsWith("|") ? -1 : undefined)
      .split("|")
      .map((cell) => cell.trim());
    headers.push({ line: i + 1, cells });
  }
  return headers;
}

test("every table header cell has text, so screen readers name each column", () => {
  const empty: string[] = [];
  const files = readdirSync(docs, { recursive: true, encoding: "utf8" }).filter((file) => file.endsWith(".mdx"));
  for (const file of files) {
    const path = resolve(docs, file);
    for (const { line, cells } of tableHeaders(path)) {
      if (cells.some((cell) => cell === "")) empty.push(`${file}:${line}`);
    }
  }
  expect(empty).toEqual([]);
});
