import { createHash } from "node:crypto";
import { existsSync, mkdirSync, readdirSync, readFileSync, writeFileSync } from "node:fs";
import { basename, dirname, relative, resolve, sep } from "node:path";
import { replaceSource } from "fumadocs-core/mdx-plugins/stringifier";
import sharp from "sharp";
import type { Plugin } from "vite";

/** What `./gradlew :examples:web` writes to `examples/build/web/pictures/examples.json`. The hash is that of the file. */
type Group = {
  file: string;
  sha256: string;
  /** `open`: the picture is a whole preview in which the first control has opened something. `OpenPicture` says what is in it. */
  examples: Record<string, { alt: string; pictures: (Picture & { container: number; open?: object })[] }>;
  /** What the first example opens, if it does. `dims`: the rest of the window is darker, as behind a dialog. */
  opened: (Picture & { dims: boolean }) | null;
};
/** What the same task writes to `screens.json`: every screen of the registry in a phone, a tablet, and a desktop window. */
type Screens = { sha256: string; screens: Record<string, Record<string, { width: number; height: number; light: string; dark: string }>> };
type Picture = {
  /** Width and height in CSS pixels. These three lists are for screens at 1x, 2x, and 3x. */
  sizes: [number, number][];
  light: string[];
  dark: string[];
};

/** The parts of a Markdown syntax tree used here. */
type MdxNode = { type: string; name?: string; attributes?: { type: string; name: string; value: unknown }[]; children?: object[]; position?: SourceNode["position"] };

type SourceFile = Parameters<typeof replaceSource>[0];
type SourceNode = Parameters<typeof replaceSource>[1];

const PREFIX = "virtual:kui-example/";
const TILES_ID = "virtual:kui-example-tiles";
const SCREENS_ID = "virtual:kui-screens";
const PACKAGE = "com.example.app.ui";

type Declaration = { name: string; code: string; imports: string[] };

/**
 * Cuts a Kotlin file into its top-level declarations. It relies on the code style of the examples: a declaration starts at
 * column 0 after a blank line, and everything inside it is indented.
 */
function parseKotlin(path: string): Declaration[] {
  const lines = readFileSync(path, "utf8").replaceAll("\r\n", "\n").trimEnd().split("\n");
  const imports = lines.filter((line) => line.startsWith("import "));
  const blocks: string[][] = [];
  let blank = true;
  for (const line of lines) {
    if (/^(package|import|\/\/) ?/.test(line)) continue;
    if (blank && /^[^\s)}]/.test(line)) blocks.push([]);
    blank = line === "";
    blocks.at(-1)?.push(line);
  }
  return blocks.map((block) => {
    const code = block.join("\n").trimEnd();
    const name = code.match(/^(?:\w+ )*(?:fun(?: <.+?>)?|val|var|class|object|interface|typealias) (?:[\w.<>]+\.)?(\w+)/m)?.[1];
    if (!name) throw new Error(`Cannot read this declaration in ${path}:\n${code}`);
    return { name, code, imports };
  });
}

const uses = (code: string, name: string) => new RegExp(`\\b${name}\\b`).test(code);

/**
 * What a reader has to copy: the example, whatever it uses from its own file, and the imports of all that, with the package of
 * the reader's project in place of `dev.kui`.
 */
export function exampleCode(directory: string, file: string, name: string): string {
  const read = (entry: string) => parseKotlin(resolve(directory, entry));
  const available = read(file);
  const example = available.find((declaration) => declaration.name === name);
  if (!example) throw new Error(`No example ${name} in ${file}`);

  const needed = new Set([example]);
  for (const { code } of needed) for (const other of available) if (uses(code, other.name)) needed.add(other);
  const shown = [example, ...available.filter((declaration) => declaration !== example && needed.has(declaration))];
  const code = shown.map((declaration) => declaration.code).join("\n\n");

  for (const other of readdirSync(directory).filter((entry) => entry.endsWith(".kt") && entry !== file)) {
    // A private helper may have the same name in several files.
    const outside = read(other).find(({ name }) => uses(code, name) && !available.some((own) => own.name === name));
    if (outside) throw new Error(`${name} in ${file} uses ${outside.name} from ${other}, which its code block would not show`);
  }

  const imports = [...new Set(shown.flatMap((declaration) => declaration.imports))].sort().filter((line) => {
    const symbol = line.match(/(\w+)$/)![1]!;
    return symbol === "getValue" || symbol === "setValue" ? / by /.test(code) : uses(code, symbol);
  });
  return `${imports.join("\n")}\n\n${code}`.replaceAll("import dev.kui.", `import ${PACKAGE}.`).trim();
}

/** Where the code of "Usage" is. The second one is for components that exist only on desktop. */
export const usageDirectories = (repoRoot: string) =>
  ["commonMain", "jvmMain"].map((sources) => resolve(repoRoot, `examples/src/${sources}/kotlin/dev/kui/usage`));

/** The shortest code that uses a component, from `examples/`, where it is compiled. `name` is that of the file. */
export function usageCode(repoRoot: string, name: string) {
  const [shared, desktop] = usageDirectories(repoRoot).map((directory) => resolve(directory, `${name}.kt`)) as [string, string];
  const path = existsSync(desktop) ? desktop : shared;
  if (!existsSync(path)) throw new Error(`<ComponentUsage name="${name}" /> needs ${path}`);
  const text = readFileSync(path, "utf8").replaceAll("\r\n", "\n");
  return { path, code: text.replace(/^package .*\n+/m, "").replaceAll("import dev.kui.", `import ${PACKAGE}.`).trim() };
}

export function kuiExamples(repoRoot: string) {
  const sources = resolve(repoRoot, "examples/src/commonMain/kotlin/dev/kui/examples");
  const output = resolve(repoRoot, "examples/build/web/pictures");
  const index = resolve(output, "examples.json");
  const app = resolve(repoRoot, "examples/build/web/app");
  let cache: string;

  function readGroups(): Group[] {
    if (!existsSync(index)) throw new Error("The examples have not been built. Run `bun run examples` in apps/docs.");
    return JSON.parse(readFileSync(index, "utf8"));
  }

  /** The build stops here when the pictures and the live version were made from other source than the code on the page. */
  function find(name: string) {
    for (const group of readGroups()) {
      const example = group.examples[name];
      if (!example) continue;
      const hash = createHash("sha256").update(readFileSync(resolve(sources, group.file))).digest("hex");
      if (hash !== group.sha256) throw new Error(`${group.file} has changed since the examples were built. Run \`bun run examples\` in apps/docs.`);
      return { file: group.file, ...example };
    }
    throw new Error(`No example named "${name}" in examples/`);
  }

  /** The same check as in `find`, for all screens at once: the preview of one can show another. */
  function readScreens(): Screens {
    const path = resolve(output, "screens.json");
    if (!existsSync(path)) throw new Error("The screens have not been drawn. Run `bun run examples` in apps/docs.");
    const { sha256, screens }: Screens = JSON.parse(readFileSync(path, "utf8"));
    const root = resolve(sources, "..");
    const files = ["previews", "screens"].flatMap((directory) =>
      readdirSync(resolve(root, directory), { recursive: true, withFileTypes: true })
        .filter((entry) => entry.isFile())
        .map((entry) => relative(root, resolve(entry.parentPath, entry.name)).split(sep).join("/")),
    );
    const hash = createHash("sha256");
    for (const file of files.sort()) hash.update(`${file}\n`).update(readFileSync(resolve(root, file)));
    if (hash.digest("hex") !== sha256) throw new Error("A screen has changed since the examples were built. Run `bun run examples` in apps/docs.");
    return { sha256, screens };
  }

  /** The same pixels in a third of the bytes. Compose can write WebP too, but only with losses. */
  async function toWebp(file: string) {
    const png = readFileSync(resolve(output, file));
    const path = resolve(cache, createHash("sha256").update(png).digest("hex").slice(0, 16), file.replace(".png", ".webp"));
    if (!existsSync(path)) {
      const webp = await sharp(png).webp({ lossless: true, effort: 6 }).toBuffer();
      mkdirSync(dirname(path), { recursive: true });
      writeFileSync(path, webp);
    }
    return path;
  }

  async function pictureModule(examples: Record<string, { alt: string; pictures: Picture[] }>) {
    const files = [...new Set(Object.values(examples).flatMap(({ pictures }) => pictures.flatMap(({ light, dark }) => [...light, ...dark])))];
    const paths = await Promise.all(files.map(toWebp));
    const imports = paths.map((path, index) => `import p${index} from ${JSON.stringify(`${path}?url&no-inline`)};`);
    const urls = (list: string[]) => `[${list.map((file) => `p${files.indexOf(file)}`).join(",")}]`;
    const entries = Object.entries(examples).map(([key, { alt, pictures }]) => {
      const list = pictures.map(({ light, dark, ...rest }) => `{...${JSON.stringify(rest)},light:${urls(light)},dark:${urls(dark)}}`);
      return `${JSON.stringify(key)}:{alt:${JSON.stringify(alt)},pictures:[${list.join(",")}]}`;
    });
    return { imports: imports.join("\n"), entries };
  }

  const plugin: Plugin = {
    name: "kui-examples",
    enforce: "pre",
    configResolved(config) {
      cache = resolve(config.cacheDir, "kui-pictures");
    },
    transform(code, id) {
      // Kotlin's loader looks for Node, and takes the `process.env` that Vite defines in development for it.
      if (id.startsWith(app) && id.endsWith(".mjs")) return { code: code.replace(/\btypeof process\b/g, '"undefined"'), map: null };
    },
    resolveId(id) {
      if (id === TILES_ID || id === SCREENS_ID || id.startsWith(PREFIX)) return `\0${id}`;
    },
    async load(id) {
      if (id.startsWith(`\0${PREFIX}`)) {
        this.addWatchFile(index);
        const name = id.slice(PREFIX.length + 1);
        const { alt, pictures } = find(name);
        const { imports, entries } = await pictureModule({ [name]: { alt, pictures } });
        return `${imports}\nexport default {name:${JSON.stringify(name)},...{${entries[0]}}[${JSON.stringify(name)}]};`;
      }
      if (id === `\0${SCREENS_ID}`) {
        this.addWatchFile(resolve(output, "screens.json"));
        const { screens } = readScreens();
        const files = Object.values(screens).flatMap((sizes) => Object.values(sizes).flatMap(({ light, dark }) => [light, dark]));
        const paths = await Promise.all(files.map(toWebp));
        const imports = paths.map((path, index) => `import p${index} from ${JSON.stringify(`${path}?url&no-inline`)};`).join("\n");
        return `${imports}\nexport default ${JSON.stringify(screens, (key, value) => (key === "light" || key === "dark" ? `<p${files.indexOf(value)}>` : value)).replace(/"<(p\d+)>"/g, "$1")};`;
      }
      if (id === `\0${TILES_ID}`) {
        this.addWatchFile(index);
        // What the first example of every component opens, or else its narrowest picture, by the slug of the page.
        const { imports, entries } = await pictureModule(
          Object.fromEntries(
            readGroups().map(({ file, examples, opened }) => {
              const { alt, pictures } = Object.values(examples)[0]!;
              return [basename(file, ".kt").replace(/(?<=[a-z])(?=[A-Z])/g, "-").toLowerCase(), { alt, pictures: [opened ?? pictures[0]!] }];
            }),
          ),
        );
        return `${imports}\nexport default {${entries.join(",")}};`;
      }
    },
  };

  /**
   * Gives every `<ComponentPreview name="ButtonSizes" />` its pictures and, as its only child, the source of the example.
   *
   * The Markdown version of a page is made from the text of the MDX file, and leaves out nodes without a position in it. So the
   * source gets the position of the tag, and its text.
   *
   * `<ComponentUsage name="Button" />` becomes a code block with `usage/Button.kt`.
   */
  const remark = () => (tree: { children: object[] }, file: SourceFile & { data: { _compiler?: { addDependency(path: string): void } } }) => {
    const names = new Set<string>();
    const visit = (node: MdxNode) => {
      if (node.name === "ComponentUsage") {
        const { path, code } = usageCode(repoRoot, String(node.attributes?.find((entry) => entry.name === "name")?.value));
        file.data._compiler?.addDependency(path);
        const source: SourceNode = { type: "code", lang: "kotlin", value: code, position: node.position };
        for (const key of Object.keys(node)) delete node[key as keyof MdxNode];
        Object.assign(node, source);
        // The syntax tree keeps this very node, so its text belongs to it and not to `source`.
        return replaceSource(file, node as SourceNode, `\`\`\`kotlin\n${code}\n\`\`\``, "markdown");
      }
      if (node.name !== "ComponentPreview") return (node.children as MdxNode[] | undefined)?.forEach(visit);
      const attribute = node.attributes?.find((entry) => entry.name === "name");
      const name = attribute?.value;
      if (!attribute || typeof name !== "string") throw new Error("<ComponentPreview> needs the name of an example");
      const example = find(name);
      file.data._compiler?.addDependency(resolve(sources, example.file));
      names.add(name);
      attribute.name = "example";
      attribute.value = { type: "mdxJsxAttributeValueExpression", value: name, data: { estree: expression(name) } };
      const code = exampleCode(sources, example.file, name);
      const source: SourceNode = { type: "code", lang: "kotlin", value: code, position: node.position };
      node.children = [source];
      replaceSource(file, source, `\`\`\`kotlin\n${code}\n\`\`\``, "markdown");
    };
    (tree.children as MdxNode[]).forEach(visit);
    for (const name of names) tree.children.unshift(importOf(name));
  };

  return { plugin, remark };
}

const expression = (name: string) =>
  ({ type: "Program", sourceType: "module", body: [{ type: "ExpressionStatement", expression: { type: "Identifier", name } }], comments: [] });

const importOf = (name: string) =>
  ({
    type: "mdxjsEsm",
    value: "",
    data: {
      estree: {
        type: "Program",
        sourceType: "module",
        comments: [],
        body: [
          {
            type: "ImportDeclaration",
            attributes: [],
            specifiers: [{ type: "ImportDefaultSpecifier", local: { type: "Identifier", name } }],
            source: { type: "Literal", value: `${PREFIX}${name}`, raw: JSON.stringify(`${PREFIX}${name}`) },
          },
        ],
      },
    },
  });
