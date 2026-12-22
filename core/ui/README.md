# core/ui

Kotlin Multiplatform module for developing and testing Kui components. Package: `dev.kui`.

This module is not the runtime users should depend on. `kui add` copies sources from `registry/` into the user's project. `core/ui` exists so the same components can be built and previewed inside this repository.

What is here now:

- `theme/`: `KuiColors`, `KuiTypography`, `KuiRadius`, `KuiSpacing`, `KuiMotion`, `KuiTheme`, `kuiFocusRing`, and the five CompositionLocals (`LocalKuiColors`, `LocalKuiTypography`, `LocalKuiRadius`, `LocalKuiSpacing`, `LocalKuiMotion`). Light uses `neutralLightColors()`, Dark uses `neutralDarkColors()`, System follows `isSystemInDarkTheme()`. `highContrast` picks `neutralHighContrastLightColors()` or `neutralHighContrastDarkColors()` instead. Passing an explicit `colors` overrides appearance; `typography` defaults to `KuiTypography.Default`.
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
- `components/spinner/`: `KuiSpinner`, also the loading state of `KuiButton` and `KuiIconButton`.
- `components/progress/`: `KuiProgress`.
- `components/skeleton/`: `KuiSkeleton`.
- `components/alert/`: `KuiAlert`, `KuiAlertTitle`, `KuiAlertDescription`, `KuiAlertVariant`.
- `components/dialog/`: `KuiDialog`, `KuiDialogHeader`, `KuiDialogTitle`, `KuiDialogDescription`, `KuiDialogContent`, `KuiDialogFooter`.
- `components/alertdialog/`: `KuiAlertDialog`.
- `components/sheet/`: `KuiSheet`, `KuiSheetSide`, `KuiSheetHeader`, `KuiSheetTitle`, `KuiSheetDescription`, `KuiSheetContent`, `KuiSheetFooter`.
- `components/drawer/`: `KuiDrawer`, `KuiDrawerState`, `rememberKuiDrawerState`, `KuiDrawerHeader`, `KuiDrawerTitle`, `KuiDrawerDescription`, `KuiDrawerContent`, `KuiDrawerFooter`.
- `components/toast/`: `KuiToaster`, `KuiToasterState`, `KuiToastAction`, `KuiToastVariant`, `KuiToastPosition`, `LocalKuiToaster`, `Modifier.kuiToastsAbove`.
- `components/modal/`: internals shared by `KuiDialog` and other modal components.
- `components/overlay/`: `KuiSide`, `KuiAlign`, `Modifier.kuiOpens`, and internals shared by everything that floats next to a control.
- `components/popover/`: `KuiPopover`, `KuiPopoverContent`, `KuiPopoverHeader`, `KuiPopoverTitle`, `KuiPopoverDescription`.
- `components/menu/`: `KuiMenuItem`, `KuiMenuCheckboxItem`, `KuiMenuRadioItem`, `KuiMenuSub`, `KuiMenuLabel`, `KuiMenuSeparator`, and internals shared by the menus and `KuiSelect`.
- `components/dropdownmenu/`: `KuiDropdownMenu`, `KuiDropdownMenuContent`.
- `components/contextmenu/`: `KuiContextMenu`.
- `components/select/`: `KuiSelect`, `KuiSelectScope`.
- `components/item/`: `KuiItem`, `KuiItemTitle`, `KuiItemDescription`, `KuiItemValue`, `KuiItemChevron`, `KuiItemGroup`, `KuiItemVariant`.
- `components/topbar/`: `KuiTopBar`, `KuiTopBarTitle`, `KuiTopBarBackButton`.
- `components/tabbar/`: `KuiTabBar`, `KuiTabBarItem`.
- `components/sidebar/`: `KuiSidebar`, `KuiSidebarGroup`, `KuiSidebarItem`, `KuiSidebarToggle`.
- `components/scaffold/`: `KuiScaffold`, `KuiNavigationItem`, `KuiScaffoldBreakpoints`, `KuiScaffoldLayout`, `LocalKuiScaffoldLayout`.
- `components/scrollarea/`: `KuiScrollArea`, `KuiScrollbar`.
- `components/table/`: `KuiTable`, `KuiTableColumn`, `KuiTableWidth`.
- `components/datatable/`: `KuiDataTable`, `KuiDataTableColumn`, `KuiDataTableState`, `KuiDataTablePagination`.

Targets and verification:

- `jvm()`: `./gradlew :core:ui:compileKotlinJvm` and `./gradlew :core:ui:jvmTest` pass. Tests cover Light/Dark/System token resolution, explicit color overrides, token locals including typography override, component variants and sizes, click handling, disabled/loading behavior, non-interactive badges, card composition, form controls (typing, external replacement, rejected edits, cursor position, undo, password masking, IME actions, Tab/Space, row-owned toggles, error/disabled/read-only semantics, and 3:1 contrast measured on rendered pixels), feedback components (progress semantics, live region, animation and motion off, right-to-left, sizes and colors), the dialog (ways to close it, focus, scrolling, semantics, and its animation frame by frame), the alert dialog (the ways to answer it, first focus, order of the buttons, loading, semantics), the sheet (sides, widths, scrolling, focus, animation), the drawer (dragging, flicks, heights, a list inside, keyboard, animation), toasts (time, stacking, swiping, replacing, semantics, 20 at once), and the contrast of labels, borders, and focus rings in every state, on every surface, in the normal and high contrast themes.
- `android`: `./gradlew :core:ui:compileAndroidMain` passes with AGP 9.4.1. Uses `kotlin { android { ... } }`; `./gradlew :core:ui:connectedAndroidDeviceTest` runs `commonTest` on a device or emulator. CI runs it on API 24 and 36. `apps/android` was also checked by hand on API 24 and 35 emulators.
- `iosArm64` / `iosSimulatorArm64`: `./gradlew :core:ui:compileKotlinIosArm64` compiles a klib on Linux. `./gradlew :core:ui:iosSimulatorArm64Test` runs `commonTest` on a simulator and needs a Mac; CI runs it.

No Material 3 or Material dependency. Components use Compose Runtime, Foundation, UI, and Animation only.
