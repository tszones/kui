import json from "@registry/theme/themes.json";
import original from "@registry/theme/files/KuiThemeDefaults.kt?raw";
import { defaultBase, parseThemeName, readTheme, resolveTheme, type Theme, type ThemeChoice, themeFile, themeName, type Themes, type Values } from "../../../../../tooling/cli/src/theme";
import type { KotlinSource } from "@/lib/registry";

// The same code as in the CLI, so what the page shows and copies is what the command writes.

export const themes = json as Themes;
export const defaultChoice: ThemeChoice = { base: defaultBase };

const defaults = readTheme(original);

/** What CSS that lacks a color gets instead. */
export const defaultValues: Values = defaults;

export const valuesOf = (choice: ThemeChoice): Theme => resolveTheme(defaults, choice, themes);
export const kotlinOf = (choice: ThemeChoice): string => themeFile(original, choice, themes);

/** The name in an address, or nothing when it is not a theme. */
export function readName(name: unknown): string | undefined {
  if (typeof name !== "string" || name.length > 200) return undefined;
  try {
    const read = themeName(parseThemeName(name, themes));
    return read === defaultBase ? undefined : read;
  } catch {
    return undefined;
  }
}

export const choiceOf = (name: string | undefined): ThemeChoice => (name === undefined ? defaultChoice : parseThemeName(name, themes));

/** What differs between two versions of a line of `KuiThemeDefaults.kt`. */
const values = [/0xFF[0-9A-F]{6}/, /\d+(?=\.dp)/, /(?<=KuiSpacing\.)\w+$/, /(?<=KuiControlSizes\.)\w+$/, /(?<=Theme: ).+$/];

/**
 * The highlighted file of the registry with the values of a theme. The highlighter runs when the site is built, so this
 * puts the new values into its HTML. They are of the same kind as the old ones and keep their color.
 */
export function highlightedAs(source: KotlinSource, code: string): KotlinSource {
  const before = source.code.split("\n");
  const after = code.trimEnd().split("\n");
  const html = source.html.split("\n");
  if (before.length !== after.length || before.length !== html.length) throw new Error("The theme file has other lines than the registry");
  const lines = html.map((line, index) => {
    if (before[index] === after[index]) return line;
    for (const value of values) {
      const [old] = before[index]!.match(value) ?? [];
      const [now] = after[index]!.match(value) ?? [];
      if (old === undefined || now === undefined) continue;
      // The value is in the last piece of text that has it: `KuiSpacing.Default` can be one piece or three.
      const at = [...line.matchAll(/(?<=>)[^<]+/g)].filter(([text]) => text.includes(old)).at(-1);
      if (!at) break;
      const start = at.index + at[0].lastIndexOf(old);
      return line.slice(0, start) + now + line.slice(start + old.length);
    }
    throw new Error(`Cannot show line ${index + 1} of the theme file`);
  });
  return { code, html: lines.join("\n") };
}
