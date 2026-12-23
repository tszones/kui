/**
 * Kept free of build-only imports: both the MDX pipeline and the registry plugin use it.
 *
 * GitHub Light's default colors keywords and function names in red `#cf222e` and purple `#8250df`, which read at 4.1:1 and
 * 3.9:1 on a highlighted line, where Fumadocs lays 10% of the foreground over the code surface. GitHub's high contrast
 * light theme keeps the same hues, darker, so every token stays at 4.7:1 or more there. GitHub Dark's default already does.
 */
export const codeThemes = { light: "github-light-high-contrast", dark: "github-dark-default" } as const;
