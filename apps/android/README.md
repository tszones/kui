# Android showcase

The main Kui Showcase app: Android first, the way the components are meant to be tried.

It shows every Kui component and three complete screens. The UI is in [`apps/mobile`](../mobile); this module has the Activity, the manifest, and the icon.

```bash
./gradlew :apps:android:installDebug      # on a connected device or emulator
./gradlew :apps:android:assembleRelease   # build/outputs/apk/release/android-release.apk
./gradlew :apps:android:bundleRelease     # build/outputs/bundle/release/android-release.aab
```

It needs Android 7 (API 24) or later. The release build is minified. The [Release](../../.github/workflows/release.yml) workflow signs it with the key in the repository secrets, so a new version installs over an older one. Without that key, a local build is signed with your debug key. The version is the one in `tooling/cli/package.json`.

The examples come from [`examples`](../../examples), so a new component shows up by itself.

## Google Play

`bundleRelease` builds the app bundle Google Play takes. It is signed with the same release key as the APK when `ANDROID_KEYSTORE` is set, and with the debug key otherwise. The [Release](../../.github/workflows/release.yml) workflow attaches `kui-showcase-<version>-android.aab` to the GitHub release next to the APK. On Play, the release key is the upload key and Play App Signing re-signs the APKs that reach devices.

The app declares no permissions, has no internet access, no account, no ads and no analytics, and sets `allowBackup="false"`. Its privacy policy is <https://kui.tszones.com/privacy/app> (source: [`apps/docs/src/routes/privacy/app.tsx`](../docs/src/routes/privacy/app.tsx)).

Store graphics and listing copy are in [`store/play`](store/play/listing.md): the 512 px icon, the 1024 × 500 feature graphic, eight 1080 × 1920 screenshots from the release build, and the text and Data safety answers. [`PLAY.md`](PLAY.md) is the step-by-step checklist for the Play Console, including what the owner has to do first.
