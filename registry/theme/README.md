# Theme template

Semantic tokens and `KuiTheme`. The files in `files/` are the distribution copy of `core/ui/src/commonMain/kotlin/dev/kui/theme/`.

`KuiTheme` provides `KuiColors`, `KuiRadius`, `KuiSpacing`, and `KuiMotion` through CompositionLocals. `Light` selects `KuiThemeDefaults.lightColors`, `Dark` selects `KuiThemeDefaults.darkColors`, `System` follows platform dark mode, and an explicit `colors` argument overrides appearance.

`themes.json` is kept by hand. It has the grays, colors, corners, and sizes that `--theme` combines; see `docs/registry.md`.

Keep `files/` in sync with `bun run registry:sync`; `bun run registry:check` verifies equality.
