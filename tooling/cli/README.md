# Kui

Copies Compose components into your project as Kotlin source you own. Made for Android and Kotlin Multiplatform mobile apps; desktop and web projects are supported as extras.

Run this in the root of your project, the directory with `settings.gradle.kts`:

```bash
npx kui-kt@latest add button
```

It finds your module and package in the Gradle files, copies the button with everything it needs, and prints the code to use it. Your choices are saved in `kui.json`. It never overwrites a file you have changed, and never edits your Gradle files.

```bash
npx kui-kt@latest list                    # every component
npx kui-kt@latest add card input          # several at once
npx kui-kt@latest add login-01            # a whole page, ready to edit
npx kui-kt@latest add icon/search icon/x  # single icons, from Lucide
npx kui-kt@latest add ./logo.svg          # an icon from your own SVG file
npx kui-kt@latest add button --dry-run    # show the plan, write nothing
```

Later, get fixes without losing what you changed:

```bash
npx kui-kt@latest diff                    # what has updates, what you changed
npx kui-kt@latest diff button             # the changes, line by line
npx kui-kt@latest update                  # new versions, merged with your changes
```

If you and the new version changed the same lines, both stay in the file between conflict markers for you to choose. See https://kui.tszones.com/docs/updating.

To choose the place yourself, add both options to the first command:

```bash
npx kui-kt@latest add button --source-dir app/src/main/java/com/example/app --package com.example.app
```

To start with colors, corners, or sizes of your own, add a theme, or change it later:

```bash
npx kui-kt@latest init --theme cool-blue-round
npx kui-kt@latest add theme --theme 7c3aed
```

See https://kui.tszones.com/docs/theming.

`bunx kui-kt@latest` works too. With pnpm, name the version: `pnpm dlx kui-kt@0.9.0`. By default pnpm passes over versions that are less than a day old, so `@latest` can run an older one. Yarn does the same and also refuses a version you name, so use `npx` there.

Almost all components work with Compose 1.8.0 and Kotlin 2.0.21, or later; on Android, `compileSdk` 35 is enough. When a component needs something newer, `add` names it and says what to raise.

Components target Android first, with iOS through Kotlin Multiplatform, and do not depend on Material. Desktop and web are extras. They are tested on Android emulators, an iOS simulator, and Linux, Windows, and macOS, not yet on a phone.

Setup, components, and all options: https://kui.tszones.com

Source: https://github.com/tszones/kui

## License

MIT

<sub>Kotlin is a trademark of the Kotlin Foundation. Kui is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.</sub>
