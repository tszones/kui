import type { RehypeCodeOptions } from "fumadocs-core/mdx-plugins/rehype-code";
import type { Element, ElementContent } from "hast";
import { toHtml } from "hast-util-to-html";

type Transformer = NonNullable<RehypeCodeOptions["transformers"]>[number];

/** So many imports are shown as they are. */
const SHORT = 3;

const textOf = (node: ElementContent): string =>
  node.type === "text" ? node.value : node.type === "element" ? node.children.map(textOf).join("") : "";
const isImport = (node: ElementContent | undefined) => node?.type === "element" && textOf(node).startsWith("import ");

/**
 * Puts the imports at the start of Kotlin code in a closed `<details>`, so that the first thing to read is the code itself. The
 * lines only move into it and everything else is drawn by `app.css`, so the text of the block is still the whole code.
 */
export const foldImports: Transformer = {
  name: "kui:fold-imports",
  code(code) {
    if (this.options.lang !== "kotlin") return;
    const { children } = code;
    const start = children.findIndex(isImport);
    if (start < 0) return;
    // There is a line break between two lines.
    let end = start;
    while (isImport(children[end + 2])) end += 2;
    const count = (end - start) / 2 + 1;
    if (count <= SHORT) return;
    const summary: Element = { type: "element", tagName: "summary", properties: { ariaLabel: `${count} imports` }, children: [] };
    const lines: Element = { type: "element", tagName: "span", properties: {}, children: children.slice(start, end + 1) as ElementContent[] };
    children.splice(start, end - start + 1, {
      type: "element",
      tagName: "details",
      properties: { className: ["kui-imports"] },
      children: [summary, lines],
    });
  },
};

/**
 * Fumadocs keeps code in MDX as one string of HTML, but not when it has more than spans in it. As React elements it would make
 * the scripts of a page a third larger, so this does the same for code with folded imports.
 */
export const foldedAsHtml: Transformer = {
  name: "kui:folded-as-html",
  pre(pre) {
    const [code] = pre.children;
    if (code?.type !== "element" || !code.children.some((node) => node.type === "element" && node.tagName === "details")) return;
    const html = toHtml(code.children);
    const literal = (value: string) => ({ type: "Literal", value, raw: JSON.stringify(value) });
    const object = { type: "ObjectExpression", properties: [{ type: "Property", kind: "init", method: false, shorthand: false, computed: false, key: literal("__html"), value: literal(html) }] };
    const element = {
      type: "mdxJsxTextElement",
      name: "code",
      attributes: [
        {
          type: "mdxJsxAttribute",
          name: "dangerouslySetInnerHTML",
          value: {
            type: "mdxJsxAttributeValueExpression",
            value: `{__html:${JSON.stringify(html)}}`,
            data: { estree: { type: "Program", sourceType: "module", comments: [], body: [{ type: "ExpressionStatement", expression: object }] } },
          },
        },
      ],
      children: [],
    };
    pre.children = [element as unknown as ElementContent];
  },
};
