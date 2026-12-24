# Android showcase

The main Kui Showcase app: Android first, the way the components are meant to be tried.

It shows every Kui component and three complete screens. The UI is in [`apps/mobile`](../mobile); this module has the Activity, the manifest, and the icon.

```bash
./gradlew :apps:android:installDebug      # on a connected device or emulator
./gradlew :apps:android:assembleRelease   # build/outputs/apk/release/android-release.apk
```

It needs Android 7 (API 24) or later. The release build is minified. The [Release](../../.github/workflows/release.yml) workflow signs it with the key in the repository secrets, so a new version installs over an older one. Without that key, a local build is signed with your debug key. The version is the one in `tooling/cli/package.json`.

The examples come from [`examples`](../../examples), so a new component shows up by itself.
