# core/ui

Kotlin Multiplatform module for developing and testing Kui components. Package: `dev.kui`.

This module is not the runtime users should depend on. `kui add` copies sources from `registry/` into the user's project. `core/ui` exists so the same components can be built and previewed inside this repository.

What is here:

- `theme/`: `KuiColors`, `KuiTypography`, `KuiRadius`, `KuiSpacing`, `KuiMotion`, `KuiTheme`, `kuiFocusRing`, and the five CompositionLocals (`LocalKuiColors`, `LocalKuiTypography`, `LocalKuiRadius`, `LocalKuiSpacing`, `LocalKuiMotion`). `KuiThemeDefaults` has the palettes, the radius, and the sizes. Light uses its `lightColors`, Dark its `darkColors`, and System follows `isSystemInDarkTheme()`. `highContrast` picks `highContrastLightColors` or `highContrastDarkColors` instead. Passing an explicit `colors` overrides appearance; `typography` defaults to `KuiTypography.Default`.
- `components/<name>/`: one directory per component, for example `components/button/` with `KuiButton`, `KuiButtonText`, `KuiButtonVariant`, and `KuiButtonSize`. [The site](https://kui.tszones.com/docs/components) shows them all.
- `components/modal/`: internals shared by the components that cover the page, such as `KuiDialog`.
- `components/menu/`: the items of a menu, and internals shared by the menus and `KuiSelect`.
- `components/overlay/`: `KuiSide`, `KuiAlign`, `Modifier.kuiOpens`, and internals shared by everything that floats next to a control.
- `components/input/KuiTextFieldSupport.kt`: internals shared by the text fields.

Tests are in `src/commonTest`, and in `src/jvmTest` if they need the desktop.

Targets and verification:

- `jvm()`: `./gradlew :core:ui:compileKotlinJvm` and `./gradlew :core:ui:jvmTest` pass.
- `android`: `./gradlew :core:ui:compileAndroidMain` passes with AGP 9.4.1. Uses `kotlin { android { ... } }`; `./gradlew :core:ui:connectedAndroidDeviceTest` runs `commonTest` on a device or emulator. CI runs it on API 24 and 36. `apps/android` was also checked by hand on API 24 and 35 emulators.
- `iosArm64` / `iosSimulatorArm64`: `./gradlew :core:ui:compileKotlinIosArm64` compiles a klib on Linux. `./gradlew :core:ui:iosSimulatorArm64Test` runs `commonTest` on a simulator and needs a Mac; CI runs it.

No Material 3 or Material dependency. Components use Compose Runtime, Foundation, UI, and Animation only.
