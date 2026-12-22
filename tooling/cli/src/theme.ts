/**
 * Themes: how one is named, which values it has, and how it gets into `KuiThemeDefaults.kt`.
 *
 * The CLI and the site both use this file, so what the site shows and copies is what the CLI writes. It works in a
 * browser, so nothing from Node belongs here.
 */

export const palettes = ["light", "dark", "highContrastLight", "highContrastDark"] as const;
export type Palette = (typeof palettes)[number];
/** Name of a color in `KuiColors` -> its value, six digits without `#`. */
export type Colors = Record<string, string>;

type Part = { title: string } & Partial<Record<Palette, Colors>>;
type Corners = { title: string; sm: number; md: number; lg: number };
type Sizes = { title: string; spacing?: string; controlSizes?: string };

/** `themes.json` of a registry. What a part does not say stays as it is in `KuiThemeDefaults.kt`. */
export type Themes = {
  schemaVersion: 1;
  bases: Record<string, Part>;
  accents: Record<string, Part>;
  corners: Record<string, Corners>;
  sizes: Record<string, Sizes>;
};

/** What was chosen. `accent` is a name from `accents` or a color of six digits. What is not set is the default. */
export type ThemeChoice = {
  base: string;
  accent?: string;
  corners?: string;
  sizes?: string;
  /** Colors and corners from somewhere else, as `packValues` writes them. It takes the place of the first three. */
  packed?: string;
};

/** All values of a theme, as they are in `KuiThemeDefaults.kt`. */
export type Theme = Record<Palette, Colors> & {
  radius: { sm: number; md: number; lg: number };
  spacing: string;
  controlSizes: string;
};

/**
 * Checks `themes.json` before anything of it gets into source code. A part cannot have a name that is also a color, like
 * `facade`, or that another list has, because a theme is named by its parts in any order.
 */
export function validateThemes(value: unknown, source: string): Themes {
  const fail = (what: string): never => {
    throw new Error(`${source}: the themes have ${what}. Update the CLI, or check the registry.`);
  };
  const record = (input: unknown, what: string) => (input && typeof input === "object" && !Array.isArray(input) ? (input as Record<string, unknown>) : fail(`no valid ${what}`));
  const themes = record(value, "content");
  if (themes.schemaVersion !== 1) fail(`schemaVersion ${JSON.stringify(themes.schemaVersion)}, which is not supported`);
  const names = new Set<string>();
  const parts = (key: string) =>
    Object.entries(record(themes[key], key)).map(([name, part]) => {
      if (!/^[a-z]{2,20}$/.test(name) || isColorCode(name) || names.has(name)) fail(`an invalid name in ${key}: ${JSON.stringify(name)}`);
      names.add(name);
      const fields = record(part, `${key}.${name}`);
      if (typeof fields.title !== "string" || !/^[\w ]{1,40}$/.test(fields.title)) fail(`no valid title for ${name}`);
      return [name, fields] as const;
    });
  for (const [name, part] of [...parts("bases"), ...parts("accents")]) {
    for (const palette of palettes) {
      for (const [role, color] of Object.entries(record(part[palette] ?? {}, `${name}.${palette}`))) {
        if (!/^[a-z]\w{0,40}$/i.test(role) || typeof color !== "string" || !isColorCode(color)) fail(`an invalid color in ${name}.${palette}`);
      }
    }
  }
  for (const [name, { sm, md, lg }] of parts("corners")) {
    if (![sm, md, lg].every((size) => Number.isInteger(size) && (size as number) >= 0 && (size as number) <= 100)) fail(`an invalid size in ${name}`);
  }
  for (const [name, { spacing, controlSizes }] of parts("sizes")) {
    if (![spacing, controlSizes].every((scale) => scale === undefined || (typeof scale === "string" && /^[A-Z]\w{0,40}$/.test(scale)))) fail(`an invalid scale in ${name}`);
  }
  if (!Object.hasOwn(record(themes.bases, "bases"), defaultBase)) fail(`no base ${defaultBase}`);
  return value as Themes;
}

/** Where the values of a theme are. */
export const themeTarget = "ui/theme/KuiThemeDefaults.kt";
export const defaultBase = "neutral";

const colorCode = /^[0-9a-f]{6}$/i;
const isColorCode = (value: string) => colorCode.test(value);

// --- Names ----------------------------------------------------------------

/** The name of a choice, such as `cool-blue-round`. Always in the same order, and without what is the default. */
export function themeName({ base, accent, corners, sizes, packed }: ThemeChoice): string {
  if (packed !== undefined) return [`${packedPrefix}${packed}`, ...(sizes === undefined ? [] : [sizes])].join("-");
  const parts = [base === defaultBase ? undefined : base, accent, corners, sizes].filter((part) => part !== undefined);
  return parts.length > 0 ? parts.join("-").toLowerCase() : defaultBase;
}

/** Reads a name, in any order of its parts. Throws an error that lists the parts there are. */
export function parseThemeName(name: string, themes: Themes): ThemeChoice {
  const choice: Partial<ThemeChoice> = {};
  const fail = (reason: string): never => {
    const list = (parts: object) => Object.keys(parts).join(", ");
    throw new Error(
      `${reason}\n` +
        "A theme is made of these, joined with a hyphen, such as cool-blue-round. Each one is optional:\n" +
        `  Base     ${list(themes.bases)}\n` +
        `  Accent   ${list(themes.accents)}, or a color such as 7c3aed\n` +
        `  Corners  ${list(themes.corners)}\n` +
        `  Sizes    ${list(themes.sizes)}`,
    );
  };
  for (const given of name.trim().split("-")) {
    if (given.startsWith(packedPrefix)) {
      if (choice.packed !== undefined) fail(`${JSON.stringify(name)} has colors from CSS twice.`);
      choice.packed = given.slice(packedPrefix.length);
      if (!unpackValues(choice.packed)) fail("The colors from CSS in this name are not complete. Copy it again.");
      continue;
    }
    const part = given.toLowerCase();
    const kind = Object.hasOwn(themes.bases, part)
      ? "base"
      : Object.hasOwn(themes.accents, part) || isColorCode(part)
        ? "accent"
        : Object.hasOwn(themes.corners, part)
          ? "corners"
          : Object.hasOwn(themes.sizes, part)
            ? "sizes"
            : fail(part === "" ? `${JSON.stringify(name)} is not a theme.` : `There is no ${JSON.stringify(part)} in the themes.`);
    if (choice[kind] !== undefined) fail(`${JSON.stringify(name)} has both ${choice[kind]} and ${part}.`);
    choice[kind] = part;
  }
  const other = choice.packed === undefined ? undefined : (choice.base ?? choice.accent ?? choice.corners);
  if (other !== undefined) fail(`Colors and corners from CSS cannot be combined with ${other}.`);
  return { ...choice, base: choice.base ?? defaultBase };
}

// Colors and corners that have no name are in the name themselves: `css.` and 105 bytes as 140 characters. A command, an
// address, and kui.json can therefore have any theme, and nothing has to be looked up. `-` keeps parts of a name apart, so
// this is Base64 with `_` and `.`, which need no quotes in a shell and no escapes in an address.

const packedPrefix = "css.";
/** The colors of `KuiColors` in its order, which is also the order in the packed name. Never change it. */
export const colorNames = [
  "background", "foreground", "card", "cardForeground", "primary", "primaryForeground", "secondary", "secondaryForeground", "muted",
  "mutedForeground", "accent", "accentForeground", "destructive", "destructiveForeground", "border", "input", "ring",
] as const;

/** What CSS has: the high contrast palettes are made from the other two. */
export type Values = { light: Colors; dark: Colors; radius: { sm: number; md: number; lg: number } };

export function packValues({ light, dark, radius }: Values): string {
  const bytes = [light, dark].flatMap((colors) => colorNames.flatMap((name) => [0, 2, 4].map((at) => parseInt(colors[name]!.slice(at, at + 2), 16))));
  return btoa(String.fromCharCode(...bytes, radius.sm, radius.md, radius.lg)).replaceAll("+", "_").replaceAll("/", ".");
}

export function unpackValues(packed: string): Values | undefined {
  if (!/^[\w.]{140}$/.test(packed)) return undefined;
  const bytes = [...atob(packed.replaceAll("_", "+").replaceAll(".", "/"))].map((character) => character.charCodeAt(0));
  const colors = (start: number) =>
    Object.fromEntries(colorNames.map((name, index) => [name, bytes.slice(start + index * 3, start + index * 3 + 3).map((byte) => byte.toString(16).padStart(2, "0")).join("").toUpperCase()]));
  const [sm, md, lg] = bytes.slice(102) as [number, number, number];
  return Math.max(sm, md, lg) > 100 ? undefined : { light: colors(0), dark: colors(51), radius: { sm, md, lg } };
}

// --- Colors ---------------------------------------------------------------

const channels = (color: string) => [0, 2, 4].map((at) => parseInt(color.slice(at, at + 2), 16) / 255) as [number, number, number];
const toLinear = (value: number) => (value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4);
const fromLinear = (value: number) => (value <= 0.0031308 ? value * 12.92 : 1.055 * value ** (1 / 2.4) - 0.055);
const toCode = (rgb: number[]) =>
  rgb.map((value) => Math.round(Math.min(1, Math.max(0, value)) * 255).toString(16).padStart(2, "0")).join("").toUpperCase();

function luminance(color: string): number {
  const [red, green, blue] = channels(color).map(toLinear) as [number, number, number];
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
}

/** WCAG 2 contrast ratio. */
export function contrast(one: string, other: string): number {
  const [light, dark] = [luminance(one), luminance(other)].sort((a, b) => b - a) as [number, number];
  return (light + 0.05) / (dark + 0.05);
}

/** `color` with this opacity, on `surface`. */
export function over(color: string, alpha: number, surface: string): string {
  const below = channels(surface);
  return toCode(channels(color).map((value, at) => value * alpha + below[at]! * (1 - alpha)));
}

/** The same color with another lightness, in Oklab. */
function withLightness(color: string, lightness: number): string {
  const [r, g, b] = channels(color).map(toLinear) as [number, number, number];
  const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
  const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
  const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
  const a = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s;
  const hue = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s;
  for (let strength = 1; ; strength = Math.max(0, strength - 0.02)) {
    const rgb = oklabToLinear(lightness, a * strength, hue * strength);
    if (strength === 0 || rgb.every((value) => value >= -0.0005 && value <= 1.0005)) return toCode(rgb.map(fromLinear));
  }
}

function oklabToLinear(lightness: number, a: number, b: number): number[] {
  const long = (lightness + 0.3963377774 * a + 0.2158037573 * b) ** 3;
  const medium = (lightness - 0.1055613458 * a - 0.0638541728 * b) ** 3;
  const short = (lightness - 0.0894841775 * a - 1.291485548 * b) ** 3;
  return [
    4.0767416621 * long - 3.3077115913 * medium + 0.2309699292 * short,
    -1.2684380046 * long + 2.6097574011 * medium - 0.3413193965 * short,
    -0.0041960863 * long - 0.7034186147 * medium + 1.707614701 * short,
  ];
}

/** As browsers do it: what a screen cannot show is cut off in each channel. */
export const fromOklab = (lightness: number, a: number, b: number): string => toCode(oklabToLinear(lightness, a, b).map(fromLinear));

function lightnessOf(color: string): number {
  const [r, g, b] = channels(color).map(toLinear) as [number, number, number];
  return (
    0.2104542553 * Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b) +
    0.793617785 * Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b) -
    0.0040720468 * Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
  );
}

/** `color`, or the nearest lightness of it that has this contrast with all `surfaces`. */
export function readable(color: string, surfaces: string[], minimum: number): string {
  const passes = (candidate: string) => surfaces.every((surface) => contrast(candidate, surface) >= minimum);
  if (passes(color)) return color.toUpperCase();
  const least = (extreme: string) => Math.min(...surfaces.map((surface) => contrast(extreme, surface)));
  const step = least("000000") >= least("FFFFFF") ? -0.005 : 0.005;
  for (let lightness = lightnessOf(color) + step; lightness > 0 && lightness < 1; lightness += step) {
    const candidate = withLightness(color, lightness);
    if (passes(candidate)) return candidate;
  }
  return step < 0 ? "000000" : "FFFFFF";
}

const surfacesOf = (colors: Colors) => [colors.background!, colors.card!, colors.muted!];
/** White if it can be read on `fill`, because that is what people expect on a color, or else black. */
const labelOn = (fill: string, minimum: number) => (contrast("FFFFFF", fill) >= minimum || contrast("FFFFFF", fill) >= contrast("000000", fill) ? "FFFFFF" : "000000");

/**
 * The accent of a palette for a color that somebody chose. The light palette has that very color. On the dark one and in
 * high contrast it would often be hard to see, so there it gets as light or as dark as it has to be. Black, white, and
 * gray turn around between light and dark, so there the colors of the base are right already.
 */
function accentFrom(color: string, palette: Palette, colors: Colors): Colors {
  const rgb = channels(color);
  if (palette !== "light" && Math.max(...rgb) - Math.min(...rgb) < 0.08) return {};
  const minimum = minimumOf(palette).text;
  const surfaces = surfacesOf(colors);
  const primary = palette === "light" ? color.toUpperCase() : readable(color, surfaces, minimum);
  const ringIsVisible = surfaces.every((surface) => contrast(primary, surface) >= minimumOf(palette).line);
  return { primary, primaryForeground: labelOn(primary, minimum), ...(ringIsVisible ? { ring: primary } : {}) };
}

/** The palette with every color that is hard to see made as light or as dark as it has to be. The others stay. */
export function readableColors(colors: Colors, palette: Palette): Colors {
  const { text, line } = minimumOf(palette);
  const result = { ...colors };
  const settle = (name: string, towards: string, passes: (fill: string) => boolean) => {
    for (let share = 0.95; share > -0.04 && !passes(result[name]!); share -= 0.05) result[name] = over(colors[name]!, Math.max(0, share), towards);
  };
  // Text is on the page, on cards, and on muted surfaces, so all three have to be light, or all three dark.
  const [ink, paper] = contrast("000000", colors.background!) >= contrast("FFFFFF", colors.background!) ? ["000000", "FFFFFF"] : ["FFFFFF", "000000"];
  // From half the luminance on, a destructive button takes the page for a light one.
  settle("background", paper!, (fill) => contrast(ink!, fill) >= text && (ink === "FFFFFF" || luminance(fill) >= 0.5));
  settle("card", result.background!, (fill) => contrast(ink!, fill) >= text);
  settle("muted", result.background!, (fill) => contrast(ink!, fill) >= text);
  const surfaces = surfacesOf(result);
  settle("secondary", result.background!, (fill) => contrast(readable(colors.secondaryForeground!, [fill], text), fill) >= text);
  settle("accent", result.background!, (fill) => {
    const ring = readable(colors.ring!, [...surfaces, fill], line);
    return contrast(readable(colors.accentForeground!, [fill], text), fill) >= text && [...surfaces, fill].every((surface) => contrast(ring, surface) >= line);
  });
  const adjust = (name: string, on: string[], minimum: number) => (result[name] = readable(colors[name]!, on, minimum));
  adjust("foreground", surfaces, text);
  adjust("cardForeground", [result.card!], text);
  adjust("mutedForeground", surfaces, text);
  adjust("secondaryForeground", [result.secondary!], text);
  adjust("accentForeground", [result.accent!], text);
  adjust("input", surfaces, line);
  adjust("ring", [...surfaces, result.accent!], line);
  if (palette.startsWith("highContrast")) adjust("border", surfaces, 3);
  // These two are text on the page and also a fill with a label of its own, so they go on until both can be read.
  const fill = (name: string, label: string, on: string[], labelContrast: (label: string) => number) => {
    for (let minimum = text; minimum < 21; minimum += 0.25) {
      adjust(name, on, minimum);
      result[label] = colors[label]!;
      if (labelContrast(result[label]!) >= text) return;
      result[label] = labelContrast("FFFFFF") >= text || labelContrast("FFFFFF") >= labelContrast("000000") ? "FFFFFF" : "000000";
      if (labelContrast(result[label]!) >= text) return;
    }
  };
  fill("primary", "primaryForeground", surfaces, (label) => contrast(label, result.primary!));
  fill("destructive", "destructiveForeground", [result.background!, result.card!], (label) =>
    Math.min(...surfaces.map((surface) => contrast(label, destructiveFill({ ...result, destructiveForeground: label }, surface)))),
  );
  return result;
}

/** The color to choose instead of one that is too light to be seen on the light palette of this theme. */
export const readableAccent = (accent: string, theme: Theme): string => readable(accent, surfacesOf(theme.light), minimumOf("light").text);

// --- The file -------------------------------------------------------------

/** `val lightColors: KuiColors = KuiColors(` … `)` */
const block = (palette: Palette) => new RegExp(`(\\n    val ${palette}Colors: KuiColors = KuiColors\\(\\n)([\\s\\S]*?)(\\n    \\))`);
const colorLine = /^(\s+(\w+) = Color\(0xFF)([0-9A-Fa-f]{6})(\),)$/gm;
const radiusBlock = /(\n    val radius: KuiRadius = KuiRadius\(\n)\s+sm = (\d+)\.dp,\n\s+md = (\d+)\.dp,\n\s+lg = (\d+)\.dp,(\n    \))/;
const scaleLine = (name: string, type: string) => new RegExp(`(\\n    val ${name}: ${type} = ${type}\\.)(\\w+)`);
const spacingLine = scaleLine("spacing", "KuiSpacing");
const controlSizesLine = scaleLine("controlSizes", "KuiControlSizes");
const nameLine = /^\/\/ Theme: .*$/m;

function find(text: string, pattern: RegExp, what: string): RegExpMatchArray {
  const match = text.match(pattern);
  if (!match) throw new Error(`KuiThemeDefaults.kt has no ${what} that this version of Kui can read.`);
  return match;
}

/** The values that are in `KuiThemeDefaults.kt`. */
export function readTheme(text: string): Theme {
  const radius = find(text, radiusBlock, "radius");
  const colors = palettes.map((palette) => {
    const lines = [...find(text, block(palette), `${palette}Colors`)[2]!.matchAll(colorLine)];
    return [palette, Object.fromEntries(lines.map((line) => [line[2]!, line[3]!.toUpperCase()]))];
  });
  return {
    ...(Object.fromEntries(colors) as Record<Palette, Colors>),
    radius: { sm: Number(radius[2]), md: Number(radius[3]), lg: Number(radius[4]) },
    spacing: find(text, spacingLine, "spacing")[2]!,
    controlSizes: find(text, controlSizesLine, "controlSizes")[2]!,
  };
}

/** The values of a choice. `original` is the theme of the registry, which has everything the choice does not change. */
export function resolveTheme(original: Theme, choice: ThemeChoice, themes: Themes): Theme {
  const sizes = choice.sizes === undefined ? undefined : themes.sizes[choice.sizes]!;
  const scales = { spacing: sizes?.spacing ?? original.spacing, controlSizes: sizes?.controlSizes ?? original.controlSizes };
  if (choice.packed !== undefined) {
    const { light, dark, radius } = unpackValues(choice.packed)!;
    return { light, dark, highContrastLight: readableColors(light, "highContrastLight"), highContrastDark: readableColors(dark, "highContrastDark"), radius, ...scales };
  }
  const base = themes.bases[choice.base]!;
  const accent = choice.accent;
  const colors = palettes.map((palette) => {
    const own = { ...original[palette], ...base[palette] };
    if (accent === undefined) return [palette, own];
    return [palette, { ...own, ...(Object.hasOwn(themes.accents, accent) ? themes.accents[accent]![palette] : accentFrom(accent, palette, own)) }];
  });
  const corners = choice.corners === undefined ? original.radius : themes.corners[choice.corners]!;
  return {
    ...(Object.fromEntries(colors) as Record<Palette, Colors>),
    radius: { sm: corners.sm, md: corners.md, lg: corners.lg },
    ...scales,
  };
}

/** `KuiThemeDefaults.kt` with these values in place of its own. Everything else in the file stays. */
export function writeTheme(text: string, name: string, theme: Theme): string {
  let result = text.replace(nameLine, `// Theme: ${name.startsWith(packedPrefix) ? "from CSS" : name}`);
  for (const palette of palettes) {
    result = result.replace(block(palette), (_, start: string, lines: string, end: string) =>
      start + lines.replace(colorLine, (line, before: string, role: string, _color: string, after: string) => (theme[palette][role] ? before + theme[palette][role] + after : line)) + end,
    );
  }
  const { sm, md, lg } = theme.radius;
  return result
    .replace(radiusBlock, (_, start: string, _sm, _md, _lg, end: string) => `${start}        sm = ${sm}.dp,\n        md = ${md}.dp,\n        lg = ${lg}.dp,${end}`)
    .replace(spacingLine, (_, start: string) => start + theme.spacing)
    .replace(controlSizesLine, (_, start: string) => start + theme.controlSizes);
}

/** The registry's `KuiThemeDefaults.kt` for a choice. */
export const themeFile = (text: string, choice: ThemeChoice, themes: Themes): string =>
  writeTheme(text, themeName(choice), resolveTheme(readTheme(text), choice, themes));

// --- Contrast -------------------------------------------------------------

/** WCAG 2.2: 1.4.3 for text and 1.4.11 for lines. The high contrast palettes promise 1.4.6 for text. */
export const minimumOf = (palette: Palette) => (palette.startsWith("highContrast") ? { text: 7, line: 4.5 } : { text: 4.5, line: 3 });

export type Check = { palette: Palette; color: string; on: string; ratio: number; minimum: number; passes: boolean };

/** What components put on what. A color is on each of its surfaces. */
const pairs: { color: string; on: string[]; kind: "text" | "line" }[] = [
  { color: "foreground", on: ["background", "card", "muted"], kind: "text" },
  { color: "cardForeground", on: ["card"], kind: "text" },
  { color: "primaryForeground", on: ["primary"], kind: "text" },
  { color: "primary", on: ["background", "card", "muted"], kind: "text" },
  { color: "secondaryForeground", on: ["secondary"], kind: "text" },
  { color: "mutedForeground", on: ["background", "card", "muted"], kind: "text" },
  { color: "accentForeground", on: ["accent"], kind: "text" },
  { color: "destructive", on: ["background", "card"], kind: "text" },
  { color: "input", on: ["background", "card", "muted"], kind: "line" },
  { color: "ring", on: ["background", "card", "muted", "accent"], kind: "line" },
];

/** The background of `KuiButton` with the variant Destructive: `destructiveFill` in `KuiColors.kt`. */
function destructiveFill(colors: Colors, surface: string): string {
  const translucent = luminance(colors.background!) < 0.5 && luminance(colors.destructiveForeground!) > 0.5;
  return translucent ? over(colors.destructive!, 0.6, surface) : colors.destructive!;
}

/** Every pair of colors that has to be told apart, with its contrast. */
export function checkContrast(theme: Theme): Check[] {
  return palettes.flatMap((palette) => {
    const colors = theme[palette];
    const minimum = minimumOf(palette);
    const check = (color: string, on: string, ratio: number, needed: number): Check => ({ palette, color, on, ratio, minimum: needed, passes: ratio >= needed });
    const checks = pairs.flatMap(({ color, on, kind }) => on.map((surface) => check(color, surface, contrast(colors[color]!, colors[surface]!), minimum[kind])));
    const fills = surfacesOf(colors).map((surface) => contrast(colors.destructiveForeground!, destructiveFill(colors, surface)));
    checks.push(check("destructiveForeground", "destructive", Math.min(...fills), minimum.text));
    // Cards and dividers are decoration, except in high contrast.
    if (palette.startsWith("highContrast")) checks.push(...["background", "card", "muted"].map((surface) => check("border", surface, contrast(colors.border!, colors[surface]!), 3)));
    return checks;
  });
}
