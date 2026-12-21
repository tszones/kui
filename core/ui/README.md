# core/ui

Kotlin Multiplatform module for developing and testing Kotlin UI components. Package: `dev.kui`.

This module is not the runtime users should depend on. `kui add` is meant to copy sources from `registry/` into the user's project. `core/ui` exists so the same components can be built and previewed inside this repository.

What is here now:

- `theme/`: color, radius, spacing, motion, and `KuiTheme` scaffolds
- `components/button/`: `KuiButton` signature and variant/size enums

What is not here:

- A compiled Android, iOS, or desktop target. `build.gradle.kts` follows the planned baseline (Kotlin 2.5.0, Compose Multiplatform 1.13.0, AGP 9.4.1) and has not been synced.
- Material 3. Components are intended to use Compose Runtime, Foundation, and UI only.
- Tests.

Do not treat the composable bodies as finished components.
