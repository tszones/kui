# core/ui

Kotlin Multiplatform module for developing and testing Kotlin UI components. Package: `dev.kui`.

This module is not the runtime users should depend on. `kui add` is meant to copy sources from `registry/` into the user's project. `core/ui` exists so the same components can be built and previewed inside this repository.

What is here now:

- `theme/`: `KuiColors`, `KuiRadius`, `KuiSpacing`, `KuiMotion`, `KuiTheme`, and the four CompositionLocals (`LocalKuiColors`, `LocalKuiRadius`, `LocalKuiSpacing`, `LocalKuiMotion`). Light uses `neutralLightColors()`, Dark uses `neutralDarkColors()`, System follows `isSystemInDarkTheme()`. Passing an explicit `colors` overrides appearance.
- `components/button/`: `KuiButton`, `KuiButtonText`, `KuiButtonVariant`, and `KuiButtonSize`. Supports Default / Secondary / Outline / Ghost / Destructive / Link, Small / Medium / Large / Icon, disabled, loading (spinner + busy semantics), hover/pressed colors, and focus ring.

Targets and verification:

- `jvm()`: `./gradlew :core:ui:compileKotlinJvm` and `./gradlew :core:ui:jvmTest` pass. Tests cover Light/Dark/System token resolution, explicit color overrides, token locals, all variants/sizes, click handling, and disabled/loading behavior.
- `android`: `./gradlew :core:ui:compileAndroidMain` passes with AGP 9.4.1. Uses `kotlin { android { ... } }`; no Android runtime test was run.
- `iosArm64` / `iosSimulatorArm64`: `./gradlew :core:ui:compileKotlinIosArm64` compiles a klib on Linux. No iOS simulator or framework link was run.

No Material 3 or Material dependency. Components use Compose Runtime, Foundation, UI, and Animation only.
