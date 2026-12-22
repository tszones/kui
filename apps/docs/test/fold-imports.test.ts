import { expect, test } from "bun:test";
import { readdirSync, readFileSync } from "node:fs";
import { resolve } from "node:path";
import { highlightHast } from "fumadocs-core/highlight";
import { rehypeCode } from "fumadocs-core/mdx-plugins/rehype-code";
import type { Element, Root, RootContent } from "hast";
import { exampleCode, usageCode } from "../vite-plugins/examples";
import { foldedAsHtml, foldImports } from "../vite-plugins/fold-imports";

const repoRoot = resolve(import.meta.dir, "../../..");
const examples = resolve(repoRoot, "examples/src/commonMain/kotlin/dev/kui");

const highlight = (code: string, lang = "kotlin") => highlightHast(code, { lang, transformers: [foldImports] });

/** What the copy button takes: `textContent` of the block. */
const textOf = (node: Root | RootContent): string => ("value" in node ? node.value : "children" in node ? node.children.map(textOf).join("") : "");

const find = (node: Root | RootContent, tagName: string): Element | undefined =>
  node.type === "element" && node.tagName === tagName ? node : "children" in node ? node.children.map((child) => find(child, tagName)).find(Boolean) : undefined;

const files = (directory: string) => readdirSync(directory, { recursive: true, encoding: "utf8" }).filter((file) => file.endsWith(".kt"));

/** All Kotlin that pages show from files: sources, examples, and usage. */
const codes = new Map([
  ...files(resolve(repoRoot, "registry")).map((file) => [file, readFileSync(resolve(repoRoot, "registry", file), "utf8").trimEnd()] as const),
  ...files(resolve(examples, "examples")).flatMap((file) =>
    [...readFileSync(resolve(examples, "examples", file), "utf8").matchAll(/^@Composable\nfun (\w+)\(/gm)].map(
      ([, name]) => [`${file} ${name}`, exampleCode(resolve(examples, "examples"), file, name!)] as const,
    ),
  ),
  ...files(resolve(examples, "usage")).map((file) => [`usage/${file}`, usageCode(repoRoot, file.slice(0, -3)).code] as const),
]);

test("copied code is the whole code, byte for byte", async () => {
  expect(codes.size).toBeGreaterThan(200);
  let folded = 0;
  for (const [name, code] of codes) {
    const tree = await highlight(code);
    expect([name, textOf(tree)]).toEqual([name, code]);
    if (find(tree, "details")) folded += 1;
  }
  expect(folded).toBeGreaterThan(150);
});

test("exactly the imports are folded, and their number is said", async () => {
  for (const [name, code] of codes) {
    const imports = code.split("\n").filter((line) => line.startsWith("import "));
    const details = find(await highlight(code), "details");
    expect([name, details && textOf(details)]).toEqual([name, imports.length > 3 ? imports.join("\n") : undefined]);
    if (!details) continue;
    expect(details.properties.open).toBeUndefined();
    expect(find(details, "summary")!.properties.ariaLabel).toBe(`${imports.length} imports`);
  }
});

test("three imports, and other languages, stay as they are", async () => {
  const code = (count: number) => `package a\n\n${Array.from({ length: count }, (_, index) => `import a.B${index}`).join("\n")}\n\nfun c() {}`;
  expect(find(await highlight(code(3)), "details")).toBeUndefined();
  expect(find(await highlight(code(4)), "details")).toBeDefined();
  expect(find(await highlight(code(4), "ts"), "details")).toBeUndefined();
});

test("code in MDX stays one string of HTML, which is a third smaller than React elements", async () => {
  const code = usageCode(repoRoot, "Sheet").code;
  const inside = { type: "element" as const, tagName: "code", properties: { className: ["language-kotlin"] }, children: [{ type: "text" as const, value: code }] };
  const tree: Root = { type: "root", children: [{ type: "element", tagName: "pre", properties: {}, children: [inside] }] };
  const transform = rehypeCode({ tokens: "html", transformers: [foldImports, foldedAsHtml] }) as unknown as (tree: Root) => Promise<void>;
  await transform(tree);
  const written = JSON.stringify(tree).match(/"value":"((?:<|\\u003c)[^]*?)","raw"/)?.[1];
  const html = JSON.parse(`"${written}"`) as string;
  expect(html).toStartWith('<details class="kui-imports"><summary aria-label="13 imports"></summary>');
  const entities: Record<string, string> = { "&lt;": "<", "&#x3C;": "<", "&amp;": "&", "&#x26;": "&", "&quot;": '"', "&#x22;": '"' };
  expect(html.replace(/<[^>]+>/g, "").replace(/&#?\w+;/g, (entity) => entities[entity] ?? entity)).toBe(code);
});
