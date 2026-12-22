# Kui

Components for Kotlin and Compose Multiplatform that you own. One command copies the source into your project, and from then on it is your code.

- **Yours to change.** There is no library to depend on and no wrapper to work around.
- **No Material.** Components use Compose Runtime, Foundation, UI, and Animation only.
- **One theme.** Colors, type, radius, spacing, and motion come from `KuiTheme`, with light and dark built in.

Documentation: https://kui.tszones.com

To look at the components first, [download the Showcase app](https://github.com/tszones/kui/releases/latest) for Windows, macOS, Linux, or Android.

## Quick start

You need Node 20 or later, or Bun with `bunx` in place of `npx`. In the root of a Compose Multiplatform project, with your own package name:

```bash
npx kui-kt@latest init --package com.example.app
npx kui-kt@latest add button card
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

`add` brings in everything a component needs, prints the Gradle modules to add, and never overwrites a file you have changed. [Installation](https://kui.tszones.com/docs/installation) has the full setup.

## Components

Button, IconButton, Badge, Card, Surface, Separator, Text, Label, Input, PasswordInput, Textarea, Checkbox, Switch, RadioGroup, Alert, Progress, Skeleton, and Spinner.

## Status

This is v0.1, and the API can still change.

| Area | State |
| --- | --- |
| Components | One set of tests, which passes on every system below |
| Desktop | Tested on Linux, Windows, and macOS |
| iOS | Tested on a simulator with iOS 26, not on a device |
| Android | Tested on emulators with Android 7, 15, and 16, not on a device |
| CLI | Tested on Linux with Node 20, 22, and 24 and Bun, and on Windows and macOS |

[CI](https://github.com/tszones/kui/actions) runs these tests again for every change.

Built with Kotlin 2.5.0 and Compose Multiplatform 1.13.0.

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
