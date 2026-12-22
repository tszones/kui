/** Reads the Neutral token values out of the Kotlin theme sources, so the site never restates them. */

export type ColorToken = { name: string; light: string; dark: string };
export type ScaleToken = { name: string; value: number };
export type TypeToken = { name: string; size: number; lineHeight: number; weight: string };

export type KuiTokens = {
  colors: ColorToken[];
  radius: ScaleToken[];
  spacing: ScaleToken[];
  motion: ScaleToken[];
  typography: TypeToken[];
  /** Opacity of solid destructive fills on dark backgrounds, from `KuiColors.destructiveFill`. */
  darkDestructiveFill: number;
};

function palette(source: string, fn: string): Map<string, string> {
  const body = source.split(`fun ${fn}(`)[1]?.split("\n)")[0];
  if (!body) throw new Error(`Could not find ${fn}() in KuiTheme.kt`);
  return new Map(
    [...body.matchAll(/(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)/g)].map((m) => [m[1]!, `#${m[2]!.toUpperCase()}`]),
  );
}

function scale(source: string, pattern: RegExp): ScaleToken[] {
  return [...source.matchAll(pattern)].map((m) => ({ name: m[1]!, value: Number(m[2]) }));
}

export function parseKuiTokens(read: (file: string) => string): KuiTokens {
  const theme = read("KuiTheme.kt");
  const light = palette(theme, "neutralLightColors");
  const dark = palette(theme, "neutralDarkColors");
  const fill = read("KuiColors.kt").match(/destructive\.copy\(alpha = destructive\.alpha \* ([\d.]+)f\)/)?.[1];
  if (!fill) throw new Error("Could not find the destructiveFill opacity in KuiColors.kt");
  const tokens: KuiTokens = {
    darkDestructiveFill: Number(fill),
    colors: [...light].map(([name, value]) => {
      const darkValue = dark.get(name);
      if (!darkValue) throw new Error(`No dark value for ${name} in KuiTheme.kt`);
      return { name, light: value, dark: darkValue };
    }),
    radius: scale(read("KuiRadius.kt"), /val (\w+): Dp = (\d+)\.dp/g),
    spacing: scale(read("KuiSpacing.kt"), /val (\w+): Dp = (\d+)\.dp/g),
    motion: scale(read("KuiMotion.kt"), /val (\w+): Int = (\d+)/g),
    typography: [
      ...read("KuiTypography.kt").matchAll(
        /val (\w+): TextStyle = TextStyle\(\s*fontSize = (\d+)\.sp,\s*fontWeight = FontWeight\.(\w+),\s*lineHeight = (\d+)\.sp/g,
      ),
    ].map((m) => ({ name: m[1]!, size: Number(m[2]), weight: m[3]!, lineHeight: Number(m[4]) })),
  };
  for (const [group, values] of Object.entries(tokens)) {
    if (Array.isArray(values) && values.length === 0) throw new Error(`Parsed no ${group} tokens from registry/theme; update vite-plugins/kotlin-theme.ts`);
  }
  return tokens;
}
