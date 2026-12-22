import { readTheme } from "../../../tooling/cli/src/theme";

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
};

function scale(source: string, pattern: RegExp): ScaleToken[] {
  return [...source.matchAll(pattern)].map((m) => ({ name: m[1]!, value: Number(m[2]) }));
}

export function parseKuiTokens(read: (file: string) => string): KuiTokens {
  const { light, dark, radius } = readTheme(read("KuiThemeDefaults.kt"));
  const tokens: KuiTokens = {
    colors: Object.entries(light).map(([name, value]) => {
      const darkValue = dark[name];
      if (!darkValue) throw new Error(`No dark value for ${name} in KuiThemeDefaults.kt`);
      return { name, light: `#${value}`, dark: `#${darkValue}` };
    }),
    radius: Object.entries(radius).map(([name, value]) => ({ name, value })),
    spacing: scale(read("KuiSpacing.kt"), /val (\w+): Dp = (\d+)\.dp/g),
    motion: scale(read("KuiMotion.kt"), /val (\w+): Int = (\d+)/g),
    typography: [
      ...read("KuiTypography.kt").matchAll(
        /val (\w+): TextStyle = TextStyle\(\s*fontSize = (\d+)\.sp,\s*fontWeight = FontWeight\.(\w+),\s*lineHeight = (\d+)\.sp/g,
      ),
    ].map((m) => ({ name: m[1]!, size: Number(m[2]), weight: m[3]!, lineHeight: Number(m[4]) })),
  };
  for (const [group, values] of Object.entries(tokens)) {
    if (values.length === 0) throw new Error(`Parsed no ${group} tokens from registry/theme; update vite-plugins/kotlin-theme.ts`);
  }
  return tokens;
}
