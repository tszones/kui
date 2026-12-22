# Theme template

Neutral semantic tokens and `KuiTheme`. These files are the distribution copy of `core/ui/src/commonMain/kotlin/dev/kui/theme/`.

`KuiTheme` provides `KuiColors`, `KuiRadius`, `KuiSpacing`, and `KuiMotion` through CompositionLocals. `Light` selects `neutralLightColors()`, `Dark` selects `neutralDarkColors()`, `System` follows platform dark mode, and an explicit `colors` argument overrides appearance. Radius/spacing/motion are immutable data classes with `Default` tokens.

Keep this directory in sync with `bun run registry:sync`; `bun run registry:check` verifies equality.
