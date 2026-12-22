import type { Element, ElementContent, Root, Text } from "hast";
import { toHtml } from "hast-util-to-html";

/**
 * The excerpts behind the home page editor. Lines and values are read from `registry/`; only the anchors are written here,
 * and the build fails when one no longer matches exactly one line.
 *
 * - `from` and `to` are the first and last line. `show` keeps only the matching lines between them and folds the rest.
 * - `edits` names the literals a visitor can change: the first group is everything before the value, the second the value.
 */
type Excerpt = {
  file: string;
  appearance?: "light" | "dark";
  from: RegExp;
  to: RegExp;
  show?: RegExp;
  edits: Record<string, RegExp>;
};

const color = (name: string) => new RegExp(`^(\\s+${name} = Color\\(0xFF)([0-9A-F]{6})\\)`);
const radius = (name: string) => new RegExp(`^(\\s+val ${name}: Dp = )(\\d+)\\.dp`);
const palette = (appearance: "light" | "dark", fn: string): Excerpt => ({
  file: "theme/files/KuiTheme.kt",
  appearance,
  from: new RegExp(`^fun ${fn}\\(`),
  to: /^\)$/,
  show: /^\s+(primary|primaryForeground|border) =/,
  edits: { primary: color("primary"), border: color("border") },
});

const excerpts: Excerpt[] = [
  {
    file: "theme/files/KuiRadius.kt",
    from: /^data class KuiRadius\($/,
    to: /^\) \{$/,
    edits: { radiusSm: radius("sm"), radiusMd: radius("md"), radiusLg: radius("lg") },
  },
  palette("light", "neutralLightColors"),
  palette("dark", "neutralDarkColors"),
  {
    file: "components/card/files/KuiCard.kt",
    from: /^\s+KuiSurface\($/,
    to: /^\s+\) \{$/,
    edits: { cardBorder: /^(\s+border = BorderStroke\()(\d+)\.dp/ },
  },
];

/** A line of code, split around its editable value when it has one. `folded` counts the lines hidden before it. */
export type EditableLine = { number: number; folded: number; html: string; edit?: { key: string; value: string; rest: string } };
export type EditableExcerpt = { file: string; target: string; appearance?: "light" | "dark"; lines: EditableLine[] };

const isElement = (node: Root["children"][number] | ElementContent): node is Element => node.type === "element";

function findLines(node: Root | Element): Element[] {
  return node.children.flatMap((child) =>
    !isElement(child) ? [] : String(child.properties.class ?? child.properties.className) === "line" ? [child] : findLines(child),
  );
}

/** The part of a highlighted line between two columns, keeping the token styles. */
function slice(line: Element, start: number, end: number): string {
  let column = 0;
  const cut = (nodes: ElementContent[]): ElementContent[] =>
    nodes.flatMap((node): ElementContent[] => {
      if (node.type === "text") {
        const value = node.value.slice(Math.max(0, start - column), Math.max(0, end - column));
        column += node.value.length;
        return value ? [{ type: "text", value } satisfies Text] : [];
      }
      if (node.type !== "element") return [];
      const children = cut(node.children);
      return children.length > 0 ? [{ ...node, children }] : [];
    });
  return toHtml(cut(line.children));
}

export async function readExcerpts(
  registry: { items: { files: { path: string; target: string }[] }[] },
  read: (file: string) => string,
  highlight: (code: string) => Promise<Root>,
): Promise<EditableExcerpt[]> {
  const files = registry.items.flatMap((item) => item.files);
  return Promise.all(
    excerpts.map(async ({ file, appearance, from, to, show, edits }) => {
      const fail = (what: string): never => {
        throw new Error(`${what} in registry/${file}; update vite-plugins/editable-source.ts`);
      };
      const target = files.find(({ path }) => path === file)?.target ?? fail("No registry item");
      const source = read(file).trimEnd();
      const code = source.split("\n");
      const highlighted = findLines(await highlight(source));
      if (highlighted.length !== code.length) fail("Highlighting changed the number of lines");

      const first = code.findIndex((line) => from.test(line));
      const last = code.findIndex((line, index) => index > first && to.test(line));
      if (first < 0 || last < 0) fail(`No excerpt ${from}`);

      const indent = Math.min(...code.slice(first, last + 1).filter(Boolean).map((line) => line.search(/\S/)));
      const found = new Set<string>();
      const lines: EditableLine[] = [];
      let folded = 0;
      for (let index = first; index <= last; index += 1) {
        const text = code[index]!;
        if (show && index !== first && index !== last && !show.test(text)) {
          folded += 1;
          continue;
        }
        const line: EditableLine = { number: index + 1, folded, html: "" };
        folded = 0;
        const node = highlighted[index]!;
        for (const [key, pattern] of Object.entries(edits)) {
          const match = text.match(pattern);
          if (!match) continue;
          if (found.has(key)) fail(`More than one ${key}`);
          found.add(key);
          const start = match[1]!.length;
          const end = start + match[2]!.length;
          line.html = slice(node, indent, start);
          line.edit = { key, value: match[2]!, rest: slice(node, end, text.length) };
        }
        if (!line.edit) line.html = slice(node, indent, text.length);
        lines.push(line);
      }
      for (const key of Object.keys(edits)) if (!found.has(key)) fail(`No value for ${key}`);
      return { file, target, appearance, lines };
    }),
  );
}
