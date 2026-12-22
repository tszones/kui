# Kui

Copies Compose components into your project as Kotlin source you own. Works in multiplatform, Android, and desktop projects.

Run this in the root of your project, the directory with `settings.gradle.kts`:

```bash
npx kui-kt@latest add button
```

It finds your module and package in the Gradle files, copies the button with everything it needs, and prints the code to use it. Your choices are saved in `kui.json`. It never overwrites a file you have changed, and never edits your Gradle files.

```bash
npx kui-kt@latest list                    # every component
npx kui-kt@latest add card input          # several at once
npx kui-kt@latest add icon/search icon/x  # single icons, from Lucide
npx kui-kt@latest add ./logo.svg          # an icon from your own SVG file
npx kui-kt@latest add button --dry-run    # show the plan, write nothing
```

To choose the place yourself, add both options to the first command:

```bash
npx kui-kt@latest add button --source-dir app/src/main/java --package com.example.app
```

`bunx kui-kt@latest` and `pnpm dlx kui-kt@latest` work too. Components need Compose 1.13.0 and Kotlin 2.2.0, or later; on Android that means `compileSdk` 37.1 and Android Gradle Plugin 9.1.0. `add` tells you when your project is older.

Components target Android, iOS, and Desktop and do not depend on Material. They are tested on Linux, Windows, macOS, an iOS simulator, and Android emulators, not yet on a phone.

Setup, components, and all options: https://kui.tszones.com

Source: https://github.com/tszones/kui

## License

MIT

<sub>Kotlin is a trademark of the Kotlin Foundation. Kui is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.</sub>
