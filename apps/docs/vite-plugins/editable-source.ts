import type { Element, ElementContent, Root, Text } from "hast";
import { toHtml } from "hast-util-to-html";

/**
 * The excerpts behind the home page editor. Lines and values are read from `registry/`; only the anchors are written here,
 * and the build fails when one no longer matches exactly one line.
 *
 * - A part goes from the line `from` to the line `to`. `show` keeps only the matching lines between them. What is left out,
 *   also between two parts, is folded.
 * - `edits` names the literals a visitor can change: the first group is everything before the value, the second the value.
 */
type Excerpt = {
  file: string;
  appearance?: "light" | "dark";
  parts: { from: RegExp; to: RegExp; show?: RegExp }[];
  edits: Record<string, RegExp>;
};

const color = (name: string) => new RegExp(`^(\\s+${name} = Color\\(0xFF)([0-9A-F]{6})\\)`);
const radius = (name: string) => new RegExp(`^(\\s+${name} = )(\\d+)\\.dp,$`);
const theme = (appearance: "light" | "dark"): Excerpt => ({
  file: "theme/files/KuiThemeDefaults.kt",
  appearance,
  parts: [
    { from: new RegExp(`^    val ${appearance}Colors: `), to: /^    \)$/, show: /^\s+(primary|primaryForeground|border) =/ },
    { from: /^    val radius: /, to: /^    \)$/ },
  ],
  edits: { primary: color("primary"), border: color("border"), radiusSm: radius("sm"), radiusMd: radius("md"), radiusLg: radius("lg") },
});

const excerpts: Excerpt[] = [
  theme("light"),
  theme("dark"),
  {
    file: "components/card/files/KuiCard.kt",
    parts: [{ from: /^\s+KuiSurface\($/, to: /^\s+\) \{$/ }],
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
  read: (file: string) => string,
  highlight: (code: string) => Promise<Root>,
): Promise<EditableExcerpt[]> {
  return Promise.all(
    excerpts.map(async ({ file, appearance, parts, edits }) => {
      const fail = (what: string): never => {
        throw new Error(`${what} in registry/${file}; update vite-plugins/editable-source.ts`);
      };
      const item = JSON.parse(read(`${file.split("/files/")[0]}/item.json`)) as { files: { path: string; target: string }[] };
      const target = item.files.find(({ path }) => path === file)?.target ?? fail("No registry item");
      const source = read(file).trimEnd();
      const code = source.split("\n");
      const highlighted = findLines(await highlight(source));
      if (highlighted.length !== code.length) fail("Highlighting changed the number of lines");

      const shown = parts.flatMap(({ from, to, show }) => {
        const first = code.findIndex((line) => from.test(line));
        const last = code.findIndex((line, index) => index > first && to.test(line));
        if (first < 0 || last < 0) fail(`No excerpt ${from}`);
        const lines = Array.from({ length: last - first + 1 }, (_, index) => first + index);
        return show ? lines.filter((index) => index === first || index === last || show.test(code[index]!)) : lines;
      });

      const indent = Math.min(...shown.map((index) => code[index]!).filter(Boolean).map((line) => line.search(/\S/)));
      const found = new Set<string>();
      const lines: EditableLine[] = [];
      for (const [at, index] of shown.entries()) {
        const text = code[index]!;
        const line: EditableLine = { number: index + 1, folded: at === 0 ? 0 : index - shown[at - 1]! - 1, html: "" };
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
