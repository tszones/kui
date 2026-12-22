/**
 * Turns an SVG file into the Kotlin source of an icon. It covers what icons and simple logos use.
 * Anything it would draw wrong, such as gradients or masks, is an error instead.
 */

type Attributes = Record<string, string>;
type Node = { tag: string; attributes: Attributes; children: Node[] };

/** Attributes that never change what is drawn, or that are handled where the element is read. */
const ignoredAttributes =
  /^(xmlns(:.*)?|xml:.*|id|class|version|baseProfile|role|focusable|tabindex|aria-.*|data-.*|inkscape:.*|sodipodi:.*|sketch:.*|serif:.*|enable-background|shape-rendering|text-rendering|image-rendering|color-rendering|color-interpolation(-filters)?|preserveAspectRatio|overflow|pointer-events|cursor|-inkscape-.*|font-.*|text-.*|line-height|letter-spacing|word-spacing|white-space|isolation|clip-rule|solid-color|solid-opacity)$/;

const inherited = [
  "fill",
  "stroke",
  "stroke-width",
  "stroke-linecap",
  "stroke-linejoin",
  "stroke-miterlimit",
  "fill-rule",
  "fill-opacity",
  "stroke-opacity",
  "color",
] as const;

const geometry: Record<string, string[]> = {
  path: ["d"],
  circle: ["cx", "cy", "r"],
  ellipse: ["cx", "cy", "rx", "ry"],
  rect: ["x", "y", "width", "height", "rx", "ry"],
  line: ["x1", "y1", "x2", "y2"],
  polyline: ["points"],
  polygon: ["points"],
};

export type SvgIcon = {
  /** The four numbers of `viewBox`. */
  viewBox: string;
  /** One line of Kotlin for each shape. */
  shapes: string[];
  imports: string[];
  /** Whether the icon has colors other than black and `currentColor`. */
  colored: boolean;
};

// --- XML ------------------------------------------------------------------

const entities: Record<string, string> = { lt: "<", gt: ">", amp: "&", quot: '"', apos: "'" };

function decode(value: string): string {
  return value.replace(/&(#x[0-9a-f]+|#\d+|\w+);/gi, (match, name: string) => {
    if (name[0] === "#") {
      const code = Number(name[1]?.toLowerCase() === "x" ? `0x${name.slice(2)}` : name.slice(1));
      return code > 0 && code <= 0x10ffff ? String.fromCodePoint(code) : match;
    }
    return entities[name] ?? match;
  });
}

function parseXml(source: string): Node {
  const root: Node = { tag: "", attributes: {}, children: [] };
  const open = [root];
  const token =
    /<!--[\s\S]*?-->|<\?[\s\S]*?\?>|<!DOCTYPE(?:[^>[]|\[[\s\S]*?\])*>|<!\[CDATA\[[\s\S]*?\]\]>|<\/([\w:.-]+)\s*>|<([\w:.-]+)((?:\s+[\w:.-]+\s*=\s*(?:"[^"<]*"|'[^'<]*'))*)\s*(\/?)>|[^<]+/gy;
  while (token.lastIndex < source.length) {
    const at = token.lastIndex;
    const match = token.exec(source);
    if (!match) throw new Error(`it is not valid XML near ${JSON.stringify(source.slice(at, at + 40))}`);
    const [, closing, opening, attributes, selfClosing] = match;
    if (closing !== undefined) {
      if (open.length < 2 || open.pop()!.tag !== closing) throw new Error(`</${closing}> closes nothing`);
    } else if (opening !== undefined) {
      const node: Node = { tag: opening, attributes: {}, children: [] };
      for (const [, name, quoted] of attributes.matchAll(/([\w:.-]+)\s*=\s*("[^"]*"|'[^']*')/g)) {
        node.attributes[name] = decode(quoted.slice(1, -1));
      }
      open[open.length - 1].children.push(node);
      if (!selfClosing) open.push(node);
    }
  }
  if (open.length > 1) throw new Error(`<${open[open.length - 1].tag}> is not closed`);
  const svg = root.children.filter(({ tag }) => tag === "svg");
  if (svg.length !== 1 || root.children.length !== 1) throw new Error("it has no <svg> element at the top");
  return svg[0];
}

/** `style="fill:red"` counts more than `fill="red"`. */
function withStyle(node: Node): Attributes {
  const { style, ...attributes } = node.attributes;
  for (const declaration of style?.split(";") ?? []) {
    const colon = declaration.indexOf(":");
    if (colon > 0) attributes[declaration.slice(0, colon).trim()] = declaration.slice(colon + 1).trim();
  }
  return attributes;
}

// --- Values ---------------------------------------------------------------

const numberPattern = /[+-]?(?:\d+\.?\d*|\.\d+)(?:e[+-]?\d+)?/iy;

function parseNumber(value: string, what: string): number {
  const match = value.trim().match(/^([+-]?(?:\d+\.?\d*|\.\d+)(?:e[+-]?\d+)?)(?:px)?$/i);
  if (!match) throw new Error(`${what}="${value}" is not a plain number`);
  return Number(match[1]);
}

/** At most six decimals: more than any icon needs, and a Float keeps about seven digits anyway. */
const plain = (value: number) => String(Number(value.toFixed(6)) + 0);
const float = (value: number) => `${plain(value)}f`;

const argumentCount: Record<string, number> = { m: 2, l: 2, h: 1, v: 1, c: 6, s: 4, q: 4, t: 2, a: 7, z: 0 };

/**
 * Checks path data against the SVG grammar. Compose reads the two flags of an arc as ordinary
 * numbers, so `a2 2 0 012 2`, which minifiers write, has to become `a2 2 0 0 1 2 2`.
 */
export function normalizePath(data: string): string {
  const commands: string[] = [];
  let changed = false;
  let at = 0;
  const skip = () => {
    while (/[\s,]/.test(data[at] ?? "")) at += 1;
  };
  skip();
  while (at < data.length) {
    const command = data[at];
    const count = argumentCount[command.toLowerCase()];
    if (count === undefined || (commands.length === 0 && command.toLowerCase() !== "m")) {
      throw new Error(`path data is not valid near ${JSON.stringify(data.slice(at, at + 20))}`);
    }
    at += 1;
    skip();
    const values: string[] = [];
    while (count > 0 && (values.length % count !== 0 || values.length === 0 || /[\d.+-]/.test(data[at] ?? ""))) {
      const isFlag = count === 7 && [3, 4].includes(values.length % 7);
      if (isFlag) {
        if (data[at] !== "0" && data[at] !== "1") throw new Error(`path data has an arc without its flags`);
        values.push(data[at]);
        at += 1;
        if (/[\d.]/.test(data[at] ?? "")) changed = true;
      } else {
        numberPattern.lastIndex = at;
        const match = numberPattern.exec(data);
        if (!match) throw new Error(`path data is not valid near ${JSON.stringify(data.slice(at, at + 20))}`);
        const isPlain = !/e/i.test(match[0]);
        if (!isPlain) changed = true;
        values.push(isPlain ? match[0] : plain(Number(match[0])));
        at += match[0].length;
      }
      skip();
    }
    commands.push(command + values.join(" "));
  }
  if (commands.length === 0) throw new Error("a path has no data");
  return changed ? commands.join("") : data.trim().replace(/\s+/g, " ");
}

type Paint = { code: string; colored: boolean } | null;

function parseColor(value: string, current: string | undefined, opacity: number): Paint {
  const color = value.trim().toLowerCase();
  if (color === "none" || color === "transparent" || opacity === 0) return null;
  if (color === "currentcolor") {
    return current && current.toLowerCase() !== "currentcolor" ? parseColor(current, undefined, opacity) : black(opacity);
  }
  if (color.startsWith("url(")) throw new Error("gradients and patterns are not supported");
  let channels: number[] | undefined;
  const hex = color.match(/^#([0-9a-f]{3,4}|[0-9a-f]{6}|[0-9a-f]{8})$/)?.[1];
  if (hex) {
    const digits = hex.length < 6 ? [...hex].map((digit) => digit + digit).join("") : hex;
    channels = digits.match(/../g)!.map((pair) => parseInt(pair, 16));
  }
  const rgb = color.match(/^rgba?\(\s*(\d+)[\s,]+(\d+)[\s,]+(\d+)(?:[\s,/]+([\d.]+))?\s*\)$/);
  if (rgb) channels = [...rgb.slice(1, 4).map(Number), ...(rgb[4] ? [Math.round(Number(rgb[4]) * 255)] : [])];
  if (color === "black") channels = [0, 0, 0];
  if (color === "white") channels = [255, 255, 255];
  if (!channels || channels.some((channel) => channel > 255)) {
    throw new Error(`the color "${value}" is not supported. Write it as #rrggbb`);
  }
  const alpha = Math.round((channels[3] ?? 255) * opacity);
  if (alpha === 0) return null;
  const [red, green, blue] = channels;
  if (red + green + blue === 0) return black(alpha / 255);
  const digits = [alpha, red, green, blue].map((channel) => channel.toString(16).padStart(2, "0")).join("");
  return { code: `Color(0x${digits.toUpperCase()})`, colored: true };
}

function black(opacity: number): Paint {
  return { code: opacity === 1 ? "Color.Black" : `Color.Black.copy(alpha = ${float(opacity)})`, colored: false };
}

// --- Shapes ---------------------------------------------------------------

/** Figma wraps everything in a clip path as large as the icon. The edge of the icon does the same. */
function clipsNothing(id: string, svg: Node, [left, top, width, height]: number[]): boolean {
  const find = (node: Node): Node | undefined =>
    node.tag === "clipPath" && node.attributes.id === id
      ? node
      : node.children.map(find).find((found) => found !== undefined);
  const clip = find(svg);
  if (!clip || clip.children.length !== 1 || clip.children[0].tag !== "rect") return false;
  const rect = clip.children[0].attributes;
  if (rect.transform || rect.rx || rect.ry || clip.attributes.transform) return false;
  const number = (value: string | undefined) => (value === undefined ? 0 : Number(value));
  return (
    number(rect.x) <= left &&
    number(rect.y) <= top &&
    number(rect.x) + number(rect.width) >= left + width &&
    number(rect.y) + number(rect.height) >= top + height
  );
}

export function convertSvg(source: string): SvgIcon {
  const svg = parseXml(source.replace(/^\uFEFF/, "").trim());
  const { viewBox, width, height } = svg.attributes;
  const box = viewBox
    ? viewBox.trim().split(/[\s,]+/).map((value) => parseNumber(value, "viewBox"))
    : [0, 0, parseNumber(width ?? "", "width"), parseNumber(height ?? "", "height")];
  if (box.length !== 4 || !(box[2] > 0) || !(box[3] > 0)) throw new Error(`viewBox="${viewBox}" is not usable`);

  const shapes: string[] = [];
  const imports = new Set<string>();
  let colored = false;

  function visit(node: Node, parent: Attributes): void {
    if (["title", "desc", "metadata"].includes(node.tag) || /^(sodipodi|inkscape):/.test(node.tag)) return;
    if (node.tag === "defs" || node.tag === "clipPath") return;
    const isGroup = node.tag === "svg" || node.tag === "g" || node.tag === "a";
    const own = geometry[node.tag];
    if (!isGroup && !own) throw new Error(`<${node.tag}> is not supported`);
    if (node.tag === "svg" && node !== svg) throw new Error("an <svg> inside another one is not supported");

    const attributes = withStyle(node);
    const style: Attributes = { ...parent };
    let opacity = 1;
    for (const [name, value] of Object.entries(attributes)) {
      if ((inherited as readonly string[]).includes(name)) {
        if (value !== "inherit") style[name] = value;
      } else if (name === "opacity") {
        opacity = parseNumber(value, name);
      } else if (name === "clip-path" && value !== "none") {
        const id = value.match(/^url\(["']?#([^"')]+)["']?\)$/)?.[1];
        if (!id || !clipsNothing(id, svg, box)) throw new Error("clip paths are not supported");
      } else if (name === "transform") {
        throw new Error("transform is not supported. `npx svgo` can work it into the shapes");
      } else if (name === "display" || name === "visibility") {
        if (value === "none" || value === "hidden" || value === "collapse") return;
      } else if (
        value !== "none" &&
        value !== "normal" &&
        !own?.includes(name) &&
        !(node === svg && ["viewBox", "width", "height", "x", "y"].includes(name)) &&
        !ignoredAttributes.test(name)
      ) {
        throw new Error(`the attribute ${name} is not supported`);
      }
    }
    if (isGroup) {
      if (opacity !== 1) throw new Error("opacity on a group is not supported. Set it on the shapes");
      for (const child of node.children) visit(child, style);
      return;
    }
    // <title> inside a shape is a tooltip; an animation would change the picture.
    for (const child of node.children) if (!["title", "desc"].includes(child.tag)) visit(child, style);
    shape(node.tag, attributes, style, opacity);
  }

  function shape(tag: string, attributes: Attributes, style: Attributes, opacity: number): void {
    const number = (name: string) => (attributes[name] === undefined ? 0 : parseNumber(attributes[name], name));
    const alpha = (name: string) => (style[name] === undefined ? 1 : parseNumber(style[name], name)) * opacity;
    const fill = tag === "line" ? null : parseColor(style.fill ?? "black", style.color, alpha("fill-opacity"));
    const strokeWidth = parseNumber(style["stroke-width"] ?? "1", "stroke-width");
    const stroke = strokeWidth > 0 ? parseColor(style.stroke ?? "none", style.color, alpha("stroke-opacity")) : null;
    if (!fill && !stroke) return;
    if (fill && stroke && opacity !== 1) throw new Error("opacity on a shape with a fill and a stroke is not supported");

    // Joins only show at corners, and caps only at the ends of a line.
    const caps: Record<string, string> = { butt: "Butt", round: "Round", square: "Square" };
    const joins: Record<string, string> = { miter: "Miter", round: "Round", bevel: "Bevel" };
    const cap = caps[style["stroke-linecap"] ?? "butt"];
    const join = joins[style["stroke-linejoin"] ?? "miter"];
    if (stroke && (!cap || !join)) throw new Error("this stroke-linecap or stroke-linejoin is not supported");
    const roundPen = !stroke || (cap === "Round" && join === "Round");
    const evenOdd = fill !== null && style["fill-rule"] === "evenodd";
    if (stroke && join === "Miter" && ![undefined, "4"].includes(style["stroke-miterlimit"])) {
      throw new Error("stroke-miterlimit is not supported");
    }

    let name = tag;
    let values: string[];
    if (tag === "circle" || tag === "ellipse") {
      const radii = tag === "circle" ? ["r"] : ["rx", "ry"];
      if (radii.some((radius) => !(number(radius) > 0))) return;
      values = ["cx", "cy", ...radii].map((key) => `${key} = ${float(number(key))}`);
    } else if (tag === "rect") {
      if (!(number("width") > 0) || !(number("height") > 0)) return;
      const auto = (value: string | undefined) => (value === "auto" ? undefined : value);
      const rx = auto(attributes.rx) ?? auto(attributes.ry);
      const ry = auto(attributes.ry) ?? auto(attributes.rx);
      const [radiusX, radiusY] = [rx, ry].map((value) => (value === undefined ? 0 : parseNumber(value, "rx")));
      if (radiusX !== radiusY) throw new Error("a <rect> with different rx and ry is not supported");
      if (radiusX > Math.min(number("width"), number("height")) / 2 && number("width") !== number("height")) {
        // SVG limits rx to half the width and ry to half the height, each on its own.
        throw new Error("a <rect> with a radius larger than half of it is not supported");
      }
      values = ["x", "y", "width", "height"].map((key) => `${key} = ${float(number(key))}`);
      if (radiusX > 0) values.push(`radius = ${float(radiusX)}`);
    } else if (tag === "line") {
      values = ["x1", "y1", "x2", "y2"].map((key) => `${key} = ${float(number(key))}`);
    } else {
      let data = attributes.d;
      if (tag !== "path") {
        name = "path";
        const points = (attributes.points ?? "").trim();
        if (points === "") return;
        data = `M${points.replace(/[\s,]+/g, " ")}${tag === "polygon" ? "z" : ""}`;
      }
      // An empty `d` draws nothing.
      if (!data?.trim() || data.trim() === "none") return;
      const normalized = normalizePath(data);
      if (normalized.length > 60_000) throw new Error("a path is too long for a Kotlin string");
      values = [JSON.stringify(normalized)];
    }

    // A circle has no ends and no corners, so any pen draws it the same way.
    if (!roundPen && !["circle", "ellipse", "path"].includes(name)) {
      const converted = asPath(name, Object.fromEntries(values.map((value) => value.split(" = ") as [string, string])));
      name = "path";
      values = [JSON.stringify(converted)];
    }
    if (evenOdd && name === "path") {
      values.push("fillType = PathFillType.EvenOdd");
      imports.add("androidx.compose.ui.graphics.PathFillType");
    }
    const paints: string[] = [];
    if (fill) paints.push(`fill = ${fill.code}`);
    if (!stroke) paints.push("stroke = null");
    else if (stroke.code !== "Color.Black") paints.push(`stroke = ${stroke.code}`);
    if (stroke && strokeWidth !== 2) paints.push(`strokeWidth = ${float(strokeWidth)}`);
    if (stroke && name === "path" && cap !== "Round") {
      paints.push(`strokeCap = StrokeCap.${cap}`);
      imports.add("androidx.compose.ui.graphics.StrokeCap");
    }
    if (stroke && name === "path" && join !== "Round") {
      paints.push(`strokeJoin = StrokeJoin.${join}`);
      imports.add("androidx.compose.ui.graphics.StrokeJoin");
    }
    if (paints.some((paint) => paint.includes("Color"))) imports.add("androidx.compose.ui.graphics.Color");
    colored ||= Boolean(fill?.colored || stroke?.colored);
    shapes.push(`${name}(${[...values, ...paints].join(", ")})`);
  }

  visit(svg, {});
  if (shapes.length === 0) throw new Error("it draws nothing");
  return { viewBox: box.map(plain).join(" "), shapes, imports: [...imports].sort(), colored };
}

/** Lines and rectangles as path data, for pens that only `path` can describe. */
function asPath(tag: string, values: Record<string, string>): string {
  const value = (name: string) => parseFloat(values[name] ?? "0");
  if (tag === "line") return `M${plain(value("x1"))} ${plain(value("y1"))}L${plain(value("x2"))} ${plain(value("y2"))}`;
  const [x, y, width, height, r] = ["x", "y", "width", "height", "radius"].map(value);
  if (r === 0) return `M${plain(x)} ${plain(y)}h${plain(width)}v${plain(height)}h${plain(-width)}z`;
  const [across, down] = [width - 2 * r, height - 2 * r].map(plain);
  const corner = (dx: number, dy: number) => `a${plain(r)} ${plain(r)} 0 0 1 ${plain(dx * r)} ${plain(dy * r)}`;
  return `M${plain(x + r)} ${plain(y)}h${across}${corner(1, 1)}v${down}${corner(-1, 1)}h-${across}${corner(-1, -1)}v-${down}${corner(1, -1)}z`;
}

// --- Kotlin ---------------------------------------------------------------

/** `chevron-down` becomes `ChevronDown`. Null when no Kotlin name can be made of it. */
export function iconPropertyName(name: string): string | null {
  const words = name.normalize("NFKD").replace(/[\u0300-\u036f]/g, "").split(/[^A-Za-z0-9]+/).filter(Boolean);
  const property = words.map((word) => word[0].toUpperCase() + word.slice(1)).join("");
  return /^[A-Z]/.test(property) ? property : null;
}

export function iconSource(
  property: string,
  svg: SvgIcon,
  options: { comment?: string; autoMirror?: boolean } = {},
): string {
  const settings = [
    JSON.stringify(property),
    ...(svg.viewBox === "0 0 24 24" ? [] : [`viewBox = ${JSON.stringify(svg.viewBox)}`]),
    ...(options.autoMirror ? ["autoMirror = true"] : []),
  ];
  return [
    ...(options.comment ? [`// ${options.comment}`] : []),
    "package dev.kui.components.icon",
    "",
    ...(svg.imports.length > 0 ? [...svg.imports.map((name) => `import ${name}`), ""] : []),
    `val KuiIcons.${property} by lazy {`,
    `    kuiIcon(${settings.join(", ")}) {`,
    ...svg.shapes.map((shape) => `        ${shape}`),
    "    }",
    "}",
    "",
  ].join("\n");
}
