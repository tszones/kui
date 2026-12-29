# Kui reference

The Kui registry for `kui-kt` 0.9.0 includes 62 components, 11 screens, and 2,204 Lucide icons. Names can change in a 0.x project. Confirm any name with MCP `search_items` or `list_components`, `npx kui-kt@latest list`, or `https://kui.tszones.com/llms.txt`.

## Commands

Run every command in the Gradle project root, the directory with `settings.gradle.kts`.

| Command | What it does |
| --- | --- |
| `npx kui-kt@latest add <item...>` | Copies one or more items and everything they need. The first run also writes `kui.json`. Never overwrites a file. |
| `npx kui-kt@latest add <item> --dry-run` | Prints the plan without writing anything. |
| `npx kui-kt@latest diff [item...]` | Shows which installed items have updates and which files you changed. Add `--json` for machine-readable output. |
| `npx kui-kt@latest update [item...]` | Installs newer versions and merges them into files you changed. Screens only when named. |
| `npx kui-kt@latest init` | Writes `kui.json` and finds the module and package. |
| `npx kui-kt@latest list` | Lists registry items. |
| `npx kui-kt@latest help` | Prints usage and this version. |

Options after the command: `--source-dir <dir>`, `--package <name>`, `--theme <name>`, `--dry-run`, `--yes` (`update`), `--registry <url-or-dir>`.

An item is a component such as `button`, a screen such as `login-01`, one icon such as `icon/search`, or an SVG file of your own such as `./logo.svg`.

## `kui.json`

```json title="kui.json"
{
  "style": "neutral",
  "package": "com.example.app",
  "sourceDir": "shared/src/commonMain/kotlin/com/example/app",
  "componentsDir": "ui/components",
  "themeDir": "ui/theme",
  "screensDir": "ui/screens"
}
```

| Field | Meaning |
| --- | --- |
| `style` | Visual style; `neutral` is the only one. |
| `package` | Your Kotlin package. Files are written under `sourceDir`; imports are `package` + directory. |
| `sourceDir` | Where Kui sources go, relative to the project root. Desktop-only components go to the same place in the JVM source set (`jvmMain` or `desktopMain`). |
| `componentsDir` | Components folder inside `sourceDir`. |
| `themeDir` | Theme folder inside `sourceDir`. |
| `screensDir` | Screens folder inside `sourceDir`; `ui/screens` when absent. |
| `theme` | Theme name saved by `--theme`. |
| `registry` | Registry URL or directory saved by `init --registry`. |

Imports follow from these fields. The last part of a folder name has no hyphens: `icon-button` is `components.iconbutton`, `radio-group` is `components.radiogroup`, and `login-01` is `screens.login01`. The install command prints the exact imports. Without `package`, sources keep `dev.kui.*`.

## Theme

Wrap the app once in `KuiTheme` and paint the background once:

```kotlin
KuiTheme {
    Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background)) {
        App()
    }
}
```

`KuiTheme` provides `LocalKuiColors`, `LocalKuiTypography`, `LocalKuiRadius`, `LocalKuiSpacing`, `LocalKuiControlSizes`, `LocalKuiMotion`, and `LocalKuiContentColor`. It follows the system light and dark setting; pass `appearance = KuiAppearance.Light` or `Dark` to pin it, and `highContrast = true` for the high-contrast palettes. Change the look in `KuiThemeDefaults.kt` in `themeDir`; `kui diff` shows those edits and `kui update` keeps them. `--theme` takes names such as `cool-blue-round` or a hex color such as `7c3aed`. `https://kui.tszones.com/themes` also turns CSS variables from tweakcn or a shadcn/ui project into a `css.` theme.

## Components by category

Every component takes `Modifier` where it makes sense, and they all read the theme. Docs: `https://kui.tszones.com/docs/components/<name>`.

| Category | Components |
| --- | --- |
| action | `button`, `button-group`, `command`, `context-menu`, `dropdown-menu`, `icon-button` |
| display | `avatar`, `badge`, `data-table`, `icon`, `table` |
| feedback | `alert`, `alert-dialog`, `dialog`, `drawer`, `empty`, `popover`, `progress`, `sheet`, `skeleton`, `spinner`, `toast`, `tooltip` |
| form | `calendar`, `checkbox`, `combobox`, `date-picker`, `date-range-picker`, `field`, `input`, `input-group`, `input-otp`, `label`, `month-picker`, `number-input`, `radio-group`, `select`, `slider`, `switch`, `textarea`, `time-picker`, `toggle`, `toggle-group` |
| layout | `accordion`, `card`, `collapsible`, `item`, `scroll-area`, `separator`, `surface` |
| navigation | `app-shell`, `breadcrumb`, `carousel`, `pagination`, `scaffold`, `sidebar`, `tab-bar`, `tabs`, `top-bar` |
| typography | `kbd`, `text` |
| desktop only | `window` (JVM desktop target only; installs into `jvmMain` or `desktopMain`) |

For [Aspect Ratio](https://kui.tszones.com/docs/components/aspect-ratio), use `androidx.compose.foundation.layout.aspectRatio` directly. It has no registry item or install command.

`get_item` returns the example Kotlin for each component in the table. The example is the shortest correct usage, with the project's package already applied when it comes from the install command.

## Screens

Screens are whole mobile pages: a state class, events, and an `after` function. They make no network requests. Docs: `https://kui.tszones.com/docs/screens`; previews: `https://kui.tszones.com/screens/<name>`.

| Name | Page | Entry composable | State class |
| --- | --- | --- | --- |
| `login-01` | Sign in | `LoginScreen(state, onEvent = { state = state.after(it) })` | `LoginState` |
| `signup-01` | Sign up | `SignUpScreen(state, onEvent = { state = state.after(it) })` | `SignUpState` |
| `onboarding-01` | Onboarding | `OnboardingScreen(state, onEvent = { state = state.after(it) })` | `OnboardingState` |
| `chat-01` | Chat | `ChatScreen(state, onEvent = { state = state.after(it) })` | `ChatState` |
| `dashboard-01` | Dashboard | `DashboardScreen(state, onEvent = { state = state.after(it) })` | `DashboardState` |
| `orders-01` | List and detail | `OrdersScreen(state, onEvent = { state = state.after(it) })` | `OrdersState` |
| `paywall-01` | Paywall | `PaywallScreen(state, onEvent = { state = state.after(it) })` | `PaywallState` |
| `profile-01` | Profile | `ProfileScreen(state, onEvent = { state = state.after(it) })` | `ProfileState` |
| `settings-01` | Settings | `SettingsScreen(state, onEvent = { state = state.after(it) })` | `SettingsState` |
| `empty-01` | Empty state | `EmptyScreen(state, onEvent = { state = state.after(it) })` | `EmptyState` |
| `error-01` | Error | `ErrorScreen(state, onEvent = { state = state.after(it) })` | `ErrorState` |

The state constructors take demo data in some screens; `get_item <screen>` returns the exact example, which compiles as it is.

## Icons

Add individual Lucide icons by name: `npx kui-kt@latest add icon/search`. This also installs `KuiIcon` and `KuiIcons` once. Use `KuiIcon(KuiIcons.Search, contentDescription = "Search")`, or pass any `ImageVector`. `search_icons` searches the 2,204 names by name, tag, or old name. `https://kui.tszones.com/icons` lists them.

## Platform and version notes

- Mobile first: Android and Kotlin Multiplatform (Android and iOS share `commonMain`). Desktop and web are extras; the site's examples also run in the browser.
- Most components need Compose Multiplatform 1.8.0 or later; components that open over the page (dialogs, menus, popovers, drawers) can need 1.10.0. On Android, `compileSdk` 35 is enough for the 1.8 through 1.11 lines.
- Components use Compose Runtime, Foundation, UI, and Animation only. No Material, and no Kui artifact in Gradle.
- `kui update` needs git: it stops before merging into files that are not committed unless you pass `--yes`.
- Commit `.kui/` with the code; it holds the checksums that `diff` and `update` compare against.

## Links

| Address | What it is |
| --- | --- |
| `https://kui.tszones.com/llms.txt` | Index of every docs page, for people and assistants |
| `https://kui.tszones.com/llms-full.txt` | Every docs page in one file |
| `https://kui.tszones.com/mcp` | Hosted MCP server and client setup (Claude Code, Cursor, VS Code, Codex CLI) |
| `https://kui.tszones.com/docs/assistants` | Prompts and project instructions for coding assistants |
| `https://kui.tszones.com/docs/installation` | Gradle setup, module layout, and supported versions |
| `https://kui.tszones.com/docs/shadcn-for-compose` | shadcn/ui and Kui side by side, and migration notes |
| `https://kui.tszones.com/docs/screens` | How screens are built and connected to data |
| `https://kui.tszones.com/docs/troubleshooting` | Common setup and build failures |

Any docs page also answers with `.md` appended, or with `Accept: text/markdown`.
