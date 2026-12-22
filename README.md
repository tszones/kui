# Kui

Components for Kotlin and Compose Multiplatform that you own. One command copies the source into your project, and from then on it is your code.

- **Yours to change.** There is no library to depend on and no wrapper to work around.
- **No Material.** Components use Compose Runtime, Foundation, UI, and Animation only.
- **One theme.** Colors, type, radius, spacing, and motion come from `KuiTheme`, with light and dark built in.

Documentation: https://kui.tszones.com

To look at the components first, download the [Showcase app](#showcase-app) for Windows, macOS, Linux, or Android.

## Quick start

You need Node 20 or later, or Bun with `bunx` in place of `npx`. In the root of a multiplatform, Android, or desktop project that uses Compose:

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

You do not need the newest Compose: most components work with 1.8.0 or later, those that open over the page need 1.10.0, and on Android `compileSdk` 35 is enough.

`add` finds your module and package, brings in everything a component needs, prints this code with your own package, and never overwrites a file you have changed. Later, `npx kui-kt@latest update` brings in new versions and [keeps your changes](https://kui.tszones.com/docs/updating). [Installation](https://kui.tszones.com/docs/installation) has the full setup.

## Showcase app

Every component with its examples, whole screens, and a panel that changes the theme while you look. The files are at the [latest release](https://github.com/tszones/kui/releases/latest). There is nothing to install except the APK.

| | Start it | The first time |
| --- | --- | --- |
| Windows 10 or later | Unzip, and open `Kui Showcase.exe`. | "Windows protected your PC" appears, because the app is not signed. Click "More info", then "Run anyway". |
| macOS | Unzip, and open the app. `arm64` is for Apple silicon, `x64` for Intel. | "Kui Showcase" Not Opened appears, because the app is not notarized. Click "Done", open System Settings, Privacy & Security, and click "Open Anyway". |
| Linux | Unpack with `tar xzf`, and run `Kui Showcase/bin/Kui Showcase`. | No message. |
| Android 7 or later | Open the APK. | Android asks to allow apps from the browser or file manager you opened it with. |

## Components

Buttons, text fields and other form controls, cards, lists, tables, dialogs, menus, messages, progress, and navigation from a top bar to a whole app frame, and for desktop apps a window with its own title bar. [Components](https://kui.tszones.com/docs/components) shows every one of them running, with its code.

[Screens](https://kui.tszones.com/screens) are whole pages made from them, such as signing in, settings, and a dashboard, for phones, tablets, and desktops: `npx kui-kt@latest add login-01`.

Icons are added one by one, so an app contains only those it uses. There are more than 2,000, all from [Lucide](https://lucide.dev/icons):

```bash
npx kui-kt@latest add icon/search icon/chevron-down
```

## Status

Kui was first published in December 2026, and the API can still change.

| Area | State |
| --- | --- |
| Components | One set of tests, which passes on desktop, iOS, and Android |
| Desktop | Tested on Linux, Windows, and macOS |
| iOS | Tested on a simulator with iOS 26, not on a device |
| Android | Tested on emulators with Android 7 and 16, not on a device |
| Web | The examples on the site, compiled to WebAssembly, tried by mouse and keyboard in Chromium, Firefox, and WebKit on Linux |
| Older versions | Tested on desktop with the first release of every Compose version from 1.8 (May 2025), and compiled for Android |
| CLI | Tested on Linux with Node 20, 22, and 24 and Bun, and on Windows and macOS |

[CI](https://github.com/tszones/kui/actions) runs these tests again for every change.

Developed with Kotlin 2.5.0 and Compose Multiplatform 1.13.0. [Supported versions](https://kui.tszones.com/docs/installation#supported-versions) has the table.

## Development

You need JDK 17 and Bun 1.4.3.

```bash
bun run check                   # every check
./gradlew :apps:showcase:run    # the components in a desktop window
./gradlew :apps:android:installDebug    # the showcase app on an Android device or emulator
```

[CONTRIBUTING.md](CONTRIBUTING.md) explains how to change or add a component, and [docs/architecture.md](docs/architecture.md) how the pieces fit together.

## License

[MIT](LICENSE). Third-party material is listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

<sub>Kotlin is a trademark of the Kotlin Foundation. Kui is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.</sub>
