# core/ui

Kotlin Multiplatform module for developing and testing Kotlin UI components. Package: `dev.kui`.

This module is not the runtime users should depend on. `kui add` copies sources from `registry/` into the user's project. `core/ui` exists so the same components can be built and previewed inside this repository.

What is here now:

- `theme/`: `KuiColors`, `KuiTypography`, `KuiRadius`, `KuiSpacing`, `KuiMotion`, `KuiTheme`, and the five CompositionLocals (`LocalKuiColors`, `LocalKuiTypography`, `LocalKuiRadius`, `LocalKuiSpacing`, `LocalKuiMotion`). Light uses `neutralLightColors()`, Dark uses `neutralDarkColors()`, System follows `isSystemInDarkTheme()`. Passing an explicit `colors` overrides appearance; `typography` defaults to `KuiTypography.Default`.
- `components/text/`: `KuiText` and `KuiTextVariant` (Display / Heading / Title / Body / Label / Caption).
- `components/surface/`: `KuiSurface`.
- `components/button/`: `KuiButton`, `KuiButtonText`, `KuiButtonVariant`, and `KuiButtonSize`. Supports Default / Secondary / Outline / Ghost / Destructive / Link, Small / Medium / Large / Icon, disabled, loading (spinner + busy semantics), hover/pressed colors, and focus ring.
- `components/iconbutton/`: `KuiIconButton`, `KuiIconButtonVariant`, `KuiIconButtonSize`.
- `components/badge/`: `KuiBadge`, `KuiBadgeVariant`.
- `components/card/`: `KuiCard`, `KuiCardHeader`, `KuiCardTitle`, `KuiCardDescription`, `KuiCardContent`, `KuiCardFooter`.
- `components/separator/`: `KuiSeparator`, `KuiSeparatorOrientation`.
- `components/label/`: `KuiLabel`.
- `components/input/`: `KuiInput`, `KuiPasswordInput`, `KuiPasswordKeyboardOptions`. `KuiTextFieldSupport.kt` holds internals shared with `KuiTextarea`.
- `components/textarea/`: `KuiTextarea`.
- `components/checkbox/`: `KuiCheckbox`.
- `components/switch/`: `KuiSwitch`.
- `components/radiogroup/`: `KuiRadioGroup`, `KuiRadioButton`.

Targets and verification:

- `jvm()`: `./gradlew :core:ui:compileKotlinJvm` and `./gradlew :core:ui:jvmTest` pass. Tests cover Light/Dark/System token resolution, explicit color overrides, token locals including typography override, all new component variants/sizes, click handling, disabled/loading behavior, non-interactive badges, card composition, and Wave 2 form controls (typing, external replacement, rejected edits, cursor position, undo, password masking, IME actions, Tab/Space, row-owned toggles, error/disabled/read-only semantics, and 3:1 contrast measured on rendered pixels).
- `android`: `./gradlew :core:ui:compileAndroidMain` passes with AGP 9.4.1. Uses `kotlin { android { ... } }`; no Android runtime test was run.
- `iosArm64` / `iosSimulatorArm64`: `./gradlew :core:ui:compileKotlinIosArm64` compiles a klib on Linux. No iOS simulator or framework link was run.

No Material 3 or Material dependency. Components use Compose Runtime, Foundation, UI, and Animation only.
