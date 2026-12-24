# Showcase

The Showcase shows every component and its states, two example forms (`Forms.kt`), and a light/dark switch.

The main Showcase app is on Android: `apps/android` hosts `apps/mobile`.

```bash
./gradlew :apps:android:installDebug    # on a connected Android device or emulator
```

This module, `apps/showcase`, is the desktop host for Windows, macOS, and Linux, included as an extra:

```bash
./gradlew :apps:showcase:run
```

It has a desktop host only. Without a GPU, for example under Xvfb, Skiko prints a GL warning and renders in software.
