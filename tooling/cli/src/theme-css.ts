/**
 * Reads the CSS variables of a shadcn/ui theme, such as an export of tweakcn.com, into the values of a Kui theme. Like
 * `theme.ts`, it works in a browser.
 */
import { colorNames, type Colors, contrast, fromOklab, over, type Values } from "./theme";

/** Variables that Kui has nothing for, and why. */
export type Unused = { names: string[]; reason: "popover" | "chart" | "sidebar" | "font" | "shadow" | "tracking" | "spacing" | "unknown" };

export type FromCss = {
  values: Values;
  /** In the CSS, and not in the theme. */
  unused: Unused[];
  /** Not in the CSS. The theme has the default there, or what follows from the other colors. */
  missing: { palette: "light" | "dark"; names: string[] }[];
  /** Values that could not be read, as they were written. The theme has the default there. */
  unreadable: { name: string; value: string }[];
};

type Variables = Map<string, string>;

const toKebab = (name: string) => name.replace(/[A-Z]/g, (letter) => `-${letter.toLowerCase()}`);
const roles = new Map<string, string>(colorNames.map((name) => [toKebab(name), name]));

const reasons: [RegExp, Unused["reason"]][] = [
  [/^popover/, "popover"],
  [/^chart-/, "chart"],
  [/^sidebar/, "sidebar"],
  [/^font-/, "font"],
  [/^shadow/, "shadow"],
  [/^(tracking-|letter-spacing)/, "tracking"],
  [/^spacing$/, "spacing"],
];

/** The variables of `:root` and `.dark`. `@theme` only gives them to Tailwind under other names. */
function readBlocks(css: string): { light: Variables; dark: Variables } {
  const blocks = { light: new Map<string, string>(), dark: new Map<string, string>() };
  for (const [, before, body] of css.replace(/\/\*[\s\S]*?\*\//g, "").matchAll(/([^{};]+)\{([^{}]*)\}/g)) {
    const selector = before!.trim();
    if (selector.startsWith("@")) continue;
    const isDark = /\.dark\b|\[data-(theme|mode)=["']?dark/.test(selector);
    if (!isDark && !/:root|\.light\b|:host|^html$/.test(selector)) continue;
    for (const [, name, value] of body!.matchAll(/--([\w-]+)\s*:\s*([^;]+)/g)) blocks[isDark ? "dark" : "light"].set(name!, value!.trim());
  }
  return blocks;
}

/** Follows `var(--other)`, also when it is in the other block, as in a browser. */
function resolve(value: string, own: Variables, root: Variables, depth = 0): string {
  if (depth > 8) return value;
  return value.replace(/var\(\s*--([\w-]+)\s*(?:,([^()]*))?\)/g, (whole, name: string, fallback?: string) => {
    const found = own.get(name) ?? root.get(name) ?? fallback?.trim();
    return found === undefined ? whole : resolve(found, own, root, depth + 1);
  });
}

const number = (text: string, whole = 1) => (text === "none" ? 0 : text.endsWith("%") ? (parseFloat(text) / 100) * whole : parseFloat(text));
const angle = (text: string) => (text.endsWith("turn") ? parseFloat(text) * 360 : text.endsWith("rad") ? (parseFloat(text) * 180) / Math.PI : number(text));
const hex = (channels: number[]) => channels.map((value) => Math.round(Math.min(1, Math.max(0, value)) * 255).toString(16).padStart(2, "0")).join("").toUpperCase();

function fromHsl(hue: number, saturation: number, lightness: number): string {
  const channel = (n: number) => {
    const k = (n + hue / 30) % 12;
    return lightness - saturation * Math.min(lightness, 1 - lightness) * Math.max(-1, Math.min(k - 3, 9 - k, 1));
  };
  return hex([channel(0), channel(8), channel(4)]);
}

/** A color as six digits and its opacity, or nothing for what is not one. `240 10% 4%` is how shadcn/ui wrote HSL before. */
export function readCssColor(value: string): { color: string; alpha: number } | undefined {
  const text = value.trim().toLowerCase();
  if (text === "white") return { color: "FFFFFF", alpha: 1 };
  if (text === "black") return { color: "000000", alpha: 1 };
  if (text === "transparent") return { color: "000000", alpha: 0 };
  const digits = text.match(/^#([0-9a-f]{3,4}|[0-9a-f]{6}|[0-9a-f]{8})$/)?.[1];
  if (digits) {
    const long = digits.length < 6 ? [...digits].map((digit) => digit + digit).join("") : digits;
    return { color: long.slice(0, 6).toUpperCase(), alpha: long.length === 8 ? parseInt(long.slice(6), 16) / 255 : 1 };
  }
  const [, name = "hsl", inside = text] = text.match(/^(rgba?|hsla?|oklch|oklab)\(([^()]*)\)$/) ?? [];
  const parts = inside.split(/[\s,/]+/).filter(Boolean);
  if (parts.length < 3 || parts.length > 4 || !parts.every((part) => /^(none|[+-]?(\d+\.?\d*|\.\d+)(e[+-]?\d+)?(%|deg|rad|turn)?)$/.test(part))) return undefined;
  const [first, second, third] = parts as [string, string, string];
  const alpha = parts[3] === undefined ? 1 : Math.min(1, Math.max(0, number(parts[3])));
  if (name.startsWith("rgb")) return { color: hex([first, second, third].map((part) => number(part, 255) / 255)), alpha };
  if (name.startsWith("hsl")) {
    if (!second.endsWith("%") || !third.endsWith("%")) return undefined;
    return { color: fromHsl(((angle(first) % 360) + 360) % 360, number(second), number(third)), alpha };
  }
  const lightness = Math.min(1, Math.max(0, number(first)));
  if (name === "oklab") return { color: fromOklab(lightness, number(second, 0.4), number(third, 0.4)), alpha };
  const chroma = number(second, 0.4);
  const hue = (angle(third) * Math.PI) / 180;
  return { color: fromOklab(lightness, chroma * Math.cos(hue), chroma * Math.sin(hue)), alpha };
}

function readLength(value: string): number | undefined {
  const [, amount, unit] = value.match(/^(\d*\.?\d+)(rem|em|px)?$/) ?? [];
  if (amount === undefined || (unit === undefined && Number(amount) !== 0)) return undefined;
  return Number(amount) * (unit === "px" ? 1 : 16);
}

/** `defaults` gives what the CSS does not have. Throws an error when there is no color in the CSS at all. */
export function readCss(css: string, defaults: Values): FromCss {
  const blocks = readBlocks(css);
  if (![...blocks.light.keys()].some((name) => roles.has(name))) {
    throw new Error("There are no colors in it. It needs a :root block with variables such as --background and --primary.");
  }
  const unreadable: FromCss["unreadable"] = [];
  const missing: FromCss["missing"] = [];
  const read = (palette: "light" | "dark"): Colors => {
    // What only `:root` has counts for dark too, as in a browser, but not for a theme without dark colors.
    const own = blocks[palette];
    const known = palette === "light" || [...own.keys()].some((name) => roles.has(name)) ? new Map([...blocks.light, ...own]) : own;
    const colors: Colors = {};
    const absent: string[] = [];
    // The background comes first, because translucent colors are laid over it.
    for (const [css, role] of roles) {
      const value = known.get(css);
      const color = value === undefined ? undefined : readCssColor(resolve(value, own, blocks.light));
      if (value !== undefined && !color && !unreadable.some((entry) => entry.name === `--${css}` && entry.value === value)) unreadable.push({ name: `--${css}`, value });
      if (value === undefined) absent.push(`--${css}`);
      const surface = role === "background" ? defaults[palette].background! : colors.background!;
      colors[role] = color ? (color.alpha < 1 ? over(color.color, color.alpha, surface) : color.color) : defaults[palette][role]!;
    }
    // Newer versions of shadcn/ui have no color for the label.
    if (!known.has("destructive-foreground") && known.has("destructive")) {
      colors.destructiveForeground = contrast("FFFFFF", colors.destructive!) >= 3 ? "FFFFFF" : "000000";
    }
    if (absent.length > 0) missing.push({ palette, names: absent });
    return colors;
  };
  const light = read("light");
  const dark = read("dark");

  let radius = defaults.radius;
  const corner = blocks.light.get("radius");
  if (corner !== undefined) {
    const size = readLength(resolve(corner, blocks.light, blocks.light));
    // In shadcn/ui, --radius is the largest one, and the others are 2 and 4 pixels less.
    if (size === undefined) unreadable.push({ name: "--radius", value: corner });
    else radius = { sm: Math.round(Math.min(100, Math.max(0, size - 4))), md: Math.round(Math.min(100, Math.max(0, size - 2))), lg: Math.round(Math.min(100, size)) };
  }

  const unused = new Map<Unused["reason"], string[]>();
  for (const name of new Set([...blocks.light.keys(), ...blocks.dark.keys()])) {
    if (roles.has(name) || name === "radius") continue;
    const reason = reasons.find(([pattern]) => pattern.test(name))?.[1] ?? "unknown";
    unused.set(reason, [...(unused.get(reason) ?? []), `--${name}`]);
  }
  return { values: { light, dark, radius }, unused: [...unused].map(([reason, names]) => ({ reason, names })), missing, unreadable };
}
