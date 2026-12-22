# Kui

Copies Compose Multiplatform components into your project as Kotlin source you own.

Run these in the root of a Compose Multiplatform project, with your own package name:

```bash
npx kui-kt@latest init --package com.example.app
npx kui-kt@latest add button card
npx kui-kt@latest list
```

- `init` writes `kui.json`, which says where source files go.
- `add` copies components together with everything they need. It never overwrites a file you have changed.
- `list` shows the available components.

Android builds need `compileSdk` 37.1 or later, because Compose 1.13.0 requires it.

The command is called `kui`. `bunx kui-kt@latest` works too.

Components target Android, iOS, and Desktop and do not depend on Material. They run on Desktop and on Android 7 and 15 emulators; iOS is compiled but not yet tested on a device.

Setup, components, and all options: https://kui.tszones.com

Source: https://github.com/tszones/kui

## License

MIT

<sub>Kotlin is a trademark of the Kotlin Foundation. Kui is not affiliated with or endorsed by the Kotlin Foundation, JetBrains, or Google.</sub>
