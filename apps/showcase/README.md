# Showcase

A Compose for Desktop app with every component and every screen of the registry. It has the examples of the site, with the same titles, from [`examples/`](../../examples).

```bash
./gradlew :apps:showcase:run
```

- `HomePage.kt` and `HomeCards.kt`: what the window opens with.
- `Catalog.kt`: the pages, the search, and the way back. A new component or screen is in the list as soon as it has a file in `examples/`.
- `Settings.kt`: the theme and the window, kept in `settings.properties` in `%APPDATA%\Kui Showcase`, `~/Library/Application Support/Kui Showcase`, or `~/.config/kui-showcase`.
- `Shortcuts.kt`: the keys, and the menu bar of macOS.
- `icons/`: the logo of the site for each system.

`.github/scripts/DriveShowcase.java` uses the packaged app with real keys, takes pictures, and measures the start and the memory:

```bash
./gradlew :apps:showcase:createDistributable
java .github/scripts/DriveShowcase.java "apps/showcase/build/compose/binaries/main/app/Kui Showcase/bin/Kui Showcase" pictures
```

The release also runs `.github/scripts/faster-start.sh`, which adds a file with the classes ready-made (`classes.aot`). The app starts with about half the work, and the download is 15 MB larger. Without that file, or when Java does not accept it, the app just starts slower.

Without a GPU, for example under Xvfb, Skiko prints a GL warning and renders in software.
