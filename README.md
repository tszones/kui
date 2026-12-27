# Kui

[![Indexed on TensorBlock MCP Index](https://mcp-index.tensorblock.co/v1/servers/kui-tszones-com-mcp-391f4a09/badge.svg)](https://www.tensorblock.co/mcp/servers/kui-tszones-com-mcp-391f4a09)

Build an Android app for your shadcn/ui site. Start with a native sign-in screen, import your website’s colors and edit the Kotlin source in your project. Kui uses Compose Multiplatform and also supports iOS, desktop and web. MIT.

[Documentation](https://kui.tszones.com) · [Components](https://kui.tszones.com/docs/components) · [GitHub](https://github.com/tszones/kui)

<img src="https://kui.tszones.com/images/android-settings-light.webp" width="320" alt="Kui's components and theme in the Android Showcase app" />

To look at the components first, [download the Showcase app for Android](https://github.com/tszones/kui/releases/latest); the desktop app for Windows, macOS, and Linux is included as an extra.

## Quick start

In an empty folder on macOS, Linux or Windows (Command Prompt), run

```bash
curl -fsSL https://kui.tszones.com/android.tgz | tar -xzkf -
```

Open `my-app` in Android Studio and run `composeApp` on a virtual phone. The [Android guide](https://kui.tszones.com/docs/shadcn-for-compose) walks you through emulator setup and applying your shadcn/ui or tweakcn colors to the sign-in screen. The form validates locally until you connect your own service.

## Add to an existing project

You need Node 20 or later, or Bun with `bunx` in place of `npx`. In the root of an Android project or a Kotlin Multiplatform mobile project that uses Compose:

```bash
npx kui-kt@latest add button
```

```kotlin
import com.example.app.ui.components.button.KuiButton
import com.example.app.ui.components.button.KuiButtonText
import com.example.app.ui.theme.KuiTheme

@Composable
fun App() {
    KuiTheme {
        KuiButton(onClick = { println("Saved") }) {
            KuiButtonText("Save changes")
        }
    }
}
```

`add` finds your module and package, brings in everything a component needs, prints this code with your own package, and never overwrites a file you have changed. Later, `npx kui-kt@latest update` brings in new versions and [keeps your changes](https://kui.tszones.com/docs/updating). [Installation](https://kui.tszones.com/docs/installation) has the full setup.

You do not need the newest Compose: most components work with 1.8.0 or later, those that open over the page need 1.10.0, and on Android `compileSdk` 35 is enough.

Using a [coding assistant](https://kui.tszones.com/docs/assistants)? Install the [Kui agent skill](https://github.com/tszones/kui/tree/main/skills/kui) with `npx skills add tszones/kui`, connect the [MCP server](https://kui.tszones.com/mcp), or give it the [Markdown index](https://kui.tszones.com/llms.txt) to find the installation steps and examples.

For a starter with release automation, [templates/kmp-app](templates/kmp-app) is a Compose Multiplatform project for Android and the desktop with Kui already installed, and a GitHub Actions workflow that builds native desktop installers and an Android APK and publishes them. [Start a KMP app](https://kui.tszones.com/docs/kmp-app) walks through it.

## What you get

- **57 components.** Buttons, text fields and other form controls, cards, lists, tables, dialogs, menus, messages, progress, and navigation from a top bar to a whole app frame, with touch sizes for phones; for desktop apps there is also a window with its own title bar. [Components](https://kui.tszones.com/docs/components) shows every one of them running, with its code.
- **11 screens.** [Screens](https://kui.tszones.com/screens) are mobile app pages made from those components, such as login, onboarding, paywall, orders, profile, and settings, for phones and tablets: `npx kui-kt@latest add login-01`.
- **2,204 icons** from [Lucide](https://lucide.dev/icons), added one at a time so an app contains only those it uses: `npx kui-kt@latest add icon/search icon/chevron-down`. [Icons](https://kui.tszones.com/icons) lists them all.
- **Android first, with iOS, desktop, and web.** Android is the main target and iOS is supported through Kotlin Multiplatform; desktop and web are extras. The examples on the site also run in the browser, compiled to WebAssembly.

## Why Kui, and how it differs from Material

- **The source is yours to change.** There is no library to depend on and no wrapper to work around: the components and the theme are `.kt` files in your project, and a file you edited is kept on the next update.
- **No Material.** Components use Compose Runtime, Foundation, UI, and Animation only, so there is no ripple to turn off and no `MaterialTheme` to keep in step with your own. An app that already uses Material can put `KuiTheme` inside `MaterialTheme` and replace one control at a time: [Using Kui with Material](https://kui.tszones.com/docs/material).
- **One theme.** Colors, type, radius, spacing, and motion come from `KuiTheme`, with light and dark built in, and every component reads from it.

[Choosing a library](https://kui.tszones.com/docs/compare) compares Kui with Material 3 and the alternatives, with the facts side by side.

## Status

Kui was first published in December 2026, and the API can still change.

| Area | State |
| --- | --- |
| Android (main target) | Tested on emulators with Android 7 and 16, not on a device |
| iOS | Supported through Kotlin Multiplatform. Tested on a simulator with iOS 26, not on a device |
| Components | One set of tests, which passes on Android, iOS, and desktop |
| Desktop (extra) | Tested on Linux, Windows, and macOS |
| Web (extra) | The examples on the site, compiled to WebAssembly, tried by mouse and keyboard in Chromium, Firefox, and WebKit on Linux |
| Older versions | Tested on desktop with the first release of every Compose version from 1.8 (May 2025), and compiled for Android |
| CLI | Tested on Linux with Node 20, 22, and 24 and Bun, and on Windows and macOS |

[CI](https://github.com/tszones/kui/actions) runs these tests again for every change.

Developed with Kotlin 2.5.0 and Compose Multiplatform 1.13.0. [Supported versions](https://kui.tszones.com/docs/installation#supported-versions) has the table.

## Development

You need JDK 17 and Bun 1.4.3.

```bash
bun run harness:changed                         # branch and working tree against origin/main
bun run check                                   # registry, JVM, screenshots, Showcase and CLI
./gradlew :apps:android:installDebug             # the showcase app on an Android device or emulator
./gradlew :apps:showcase:run                     # the desktop showcase, an extra
```

[CONTRIBUTING.md](CONTRIBUTING.md) explains how to change or add a component, and [docs/architecture.md](docs/architecture.md) how the pieces fit together.

## License

[MIT](LICENSE). Third-party material is listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

<sub>Kotlin is a trademark of the Kotlin Foundation. Kui is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.</sub>
