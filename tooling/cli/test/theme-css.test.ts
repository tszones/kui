import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { checkContrast, colorNames, packValues, parseThemeName, readableColors, readTheme, resolveTheme, themeFile, themeName, unpackValues, validateThemes } from "../src/theme";
import { readCss, readCssColor } from "../src/theme-css";
import { repoRoot } from "./helpers";

const original = readFileSync(join(repoRoot, "registry/theme/files/KuiThemeDefaults.kt"), "utf8").replaceAll("\r\n", "\n");
const themes = validateThemes(JSON.parse(readFileSync(join(repoRoot, "registry/theme/themes.json"), "utf8")), "themes.json");
const defaults = readTheme(original);

/** The form of an export from tweakcn.com, with fewer shadows. */
const exported = `
:root {
  --background: oklch(0.9754 0.0084 325.6414);
  --foreground: oklch(0.3257 0.1161 325.0372);
  --card: oklch(0.9754 0.0084 325.6414);
  --card-foreground: oklch(0.3257 0.1161 325.0372);
  --popover: oklch(1.0000 0 0);
  --popover-foreground: oklch(0.3257 0.1161 325.0372);
  --primary: oklch(0.5316 0.1409 355.1999);
  --primary-foreground: oklch(1.0000 0 0);
  --secondary: oklch(0.8696 0.0675 334.8991);
  --secondary-foreground: oklch(0.4448 0.1341 324.7991);
  --muted: oklch(0.9395 0.0260 331.5454);
  --muted-foreground: oklch(0.4924 0.1244 324.4523);
  --accent: oklch(0.8696 0.0675 334.8991);
  --accent-foreground: oklch(0.4448 0.1341 324.7991);
  --destructive: oklch(0.5248 0.1368 20.8317);
  --destructive-foreground: oklch(1.0000 0 0);
  --border: oklch(0.8568 0.0829 328.9110);
  --input: oklch(0.8517 0.0558 336.6002);
  --ring: oklch(0.5916 0.2180 0.5844);
  --chart-1: oklch(0.6038 0.2363 344.4657);
  --sidebar: oklch(0.9360 0.0288 320.5788);
  --font-sans: Inter, sans-serif;
  --radius: 0.5rem;
  --shadow-sm: 0 1px 3px 0px hsl(0 0% 0% / 0.10), 0 1px 2px -1px hsl(0 0% 0% / 0.10);
  --tracking-normal: 0em;
  --spacing: 0.25rem;
  --brand-glow: red;
}

.dark {
  --background: oklch(0.2409 0.0201 307.5346);
  --foreground: oklch(0.8398 0.0387 309.5391);
  --card: oklch(0.2803 0.0232 307.5413);
  --card-foreground: oklch(0.8456 0.0302 341.4597);
  --primary: oklch(0.4607 0.1853 4.0994);
  --primary-foreground: oklch(0.8560 0.0618 346.3684);
  --secondary: oklch(0.3137 0.0306 310.0610);
  --secondary-foreground: oklch(0.8483 0.0382 307.9613);
  --muted: oklch(0.2634 0.0219 309.4748);
  --muted-foreground: oklch(0.7940 0.0372 307.1032);
  --accent: oklch(0.3649 0.0508 308.4911);
  --accent-foreground: oklch(0.9647 0.0091 341.8035);
  --destructive: oklch(0.2258 0.0524 12.6119);
  --destructive-foreground: oklch(1.0000 0 0);
  --border: oklch(0.3286 0.0154 343.4461);
  --input: oklch(0.3387 0.0195 332.8347);
  --ring: oklch(0.5916 0.2180 0.5844);
}

@theme inline {
  --color-background: var(--background);
  --radius-sm: calc(var(--radius) - 4px);
}
`;

describe("colors in CSS", () => {
  const read = (value: string) => readCssColor(value)?.color;

  test("every way to write one", () => {
    // The values that Chromium gives for these.
    for (const [value, color] of Object.entries({
      "#7c3aed": "7C3AED",
      "#fff": "FFFFFF",
      "rgb(124, 58, 237)": "7C3AED",
      "rgb(100% 0% 0%)": "FF0000",
      "hsl(262 83% 58%)": "7C3BED",
      "240 10% 3.9%": "09090B",
      "oklch(1 0 0)": "FFFFFF",
      "oklch(0.145 0 0)": "0A0A0A",
      "oklch(0.577 0.245 27.325)": "E7000B",
      "oklch(62.3% 0.214 259.815deg)": "2B7FFF",
      white: "FFFFFF",
    })) expect([value, read(value)]).toEqual([value, color]);
  });

  test("opacity is kept, and other things are not colors", () => {
    expect(readCssColor("oklch(1 0 0 / 10%)")).toEqual({ color: "FFFFFF", alpha: 0.1 });
    expect(readCssColor("#ff000080")!.alpha).toBeCloseTo(0.5, 2);
    for (const value of ["red-ish", "0.5rem", "oklch(1 0)", "var(--x)", "url(x)", "10 20 30", ""]) expect(readCssColor(value)).toBeUndefined();
  });
});

describe("CSS variables", () => {
  test("every color and the corners are taken over, and the rest is named", () => {
    const { values, unused, missing, unreadable } = readCss(exported, defaults);
    expect(values.light).toMatchObject({ background: "FAF5FA", primary: "A84370", primaryForeground: "FFFFFF" });
    expect(values.dark.background).toBe("221D27");
    expect(values.radius).toEqual({ sm: 4, md: 6, lg: 8 });
    expect(missing).toEqual([]);
    expect(unreadable).toEqual([]);
    expect(unused).toEqual([
      { reason: "popover", names: ["--popover", "--popover-foreground"] },
      { reason: "chart", names: ["--chart-1"] },
      { reason: "sidebar", names: ["--sidebar"] },
      { reason: "font", names: ["--font-sans"] },
      { reason: "shadow", names: ["--shadow-sm"] },
      { reason: "tracking", names: ["--tracking-normal"] },
      { reason: "spacing", names: ["--spacing"] },
      { reason: "unknown", names: ["--brand-glow"] },
    ]);
  });

  test("what is not there, or cannot be read, is named and has the default", () => {
    const { values, missing, unreadable } = readCss(":root { --primary: 262 83% 58%; --border: color-mix(in srgb, red, blue); --radius: big; }", defaults);
    expect(values.light.primary).toBe("7C3BED");
    expect(values.light.border).toBe(defaults.light.border!);
    expect(values.dark).toEqual(defaults.dark);
    expect(values.radius).toEqual(defaults.radius);
    expect(unreadable.map(({ name }) => name)).toEqual(["--border", "--radius"]);
    expect(missing.map(({ palette, names }) => [palette, names.length])).toEqual([["light", 15], ["dark", 17]]);
    expect(() => readCss("body { color: red }", defaults)).toThrow("There are no colors in it");
  });

  test("variables that name others, and translucent lines", () => {
    const { values } = readCss(":root { --white: #ffffff; --background: var(--white); --primary: var(--none, #123456); } .dark { --background: #000; --border: rgb(255 255 255 / 10%) }", defaults);
    expect(values.light.background).toBe("FFFFFF");
    expect(values.light.primary).toBe("123456");
    // As in a browser: what .dark does not set is that of :root.
    expect(values.dark.primary).toBe("123456");
    expect(values.dark.border).toBe("1A1A1A");
  });
});

describe("a theme from CSS", () => {
  const { values } = readCss(exported, defaults);
  const packed = packValues(values);

  test("is in its name, which goes into a command and an address as it is", () => {
    const name = themeName({ base: "neutral", packed, sizes: "compact" });
    expect(name).toMatch(/^css\.[\w.]{140}-compact$/);
    expect(encodeURIComponent(name)).toBe(name);
    expect(parseThemeName(name, themes)).toEqual({ base: "neutral", packed, sizes: "compact" });
    expect(unpackValues(packed)).toEqual(values);
    expect(() => parseThemeName(`${name}-blue`, themes)).toThrow("cannot be combined with blue");
    expect(() => parseThemeName(name.slice(0, 60), themes)).toThrow("not complete");
  });

  test("is written into the Kotlin file with its own colors", () => {
    const text = themeFile(original, { base: "neutral", packed }, themes);
    expect(text).toContain("// Theme: from CSS\n");
    const written = readTheme(text);
    expect(written).toMatchObject({ ...values, spacing: "Default" });
    expect(Object.keys(written.light)).toEqual([...colorNames]);
  });

  test("has high contrast palettes that can be read, and the others can be adjusted", () => {
    const failed = (theme: typeof defaults) => checkContrast(theme).filter(({ passes }) => !passes);
    const exact = resolveTheme(defaults, { base: "neutral", packed }, themes);
    expect(failed(exact).map(({ palette }) => palette)).not.toContain("highContrastLight");
    expect(failed(exact).map(({ palette }) => palette)).not.toContain("highContrastDark");
    expect(failed(exact).map(({ color }) => color)).toContain("input");
    const better = packValues({ light: readableColors(values.light, "light"), dark: readableColors(values.dark, "dark"), radius: values.radius });
    expect(failed(resolveTheme(defaults, { base: "neutral", packed: better }, themes))).toEqual([]);
  });

  test("any colors can be adjusted until they can be read", () => {
    let seed = 7;
    const random = () => ((seed = (seed * 1103515245 + 12345) % 2147483648) / 2147483648);
    const color = () => Math.floor(random() * 0xffffff).toString(16).padStart(6, "0").toUpperCase();
    for (let round = 0; round < 30; round += 1) {
      const colors = () => Object.fromEntries(colorNames.map((name) => [name, color()]));
      const light = colors();
      const dark = colors();
      const theme = { ...defaults, light: readableColors(light, "light"), dark: readableColors(dark, "dark"), highContrastLight: readableColors(light, "highContrastLight"), highContrastDark: readableColors(dark, "highContrastDark") };
      expect(checkContrast(theme).filter(({ passes }) => !passes)).toEqual([]);
    }
  });
});
