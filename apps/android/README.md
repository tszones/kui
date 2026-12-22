# Android showcase

An Android app that shows every Kui component and three complete screens. The UI is in [`apps/mobile`](../mobile); this module has the Activity, the manifest, and the icon.

```bash
./gradlew :apps:android:installDebug      # on a connected device or emulator
./gradlew :apps:android:assembleRelease   # build/outputs/apk/release/android-release.apk
```

It needs Android 7 (API 24) or later. The release build is minified but signed with the debug key, so it can be installed by hand and not published to a store.

To add a component, add a line to `Catalog.kt` in `apps/mobile`.
