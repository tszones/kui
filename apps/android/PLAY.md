# Publishing the Kui app on Google Play

A checklist for the owner and for whoever maintains the app later. The app is the Kui showcase (`com.tszones.kui`): 56 components and complete screens, all local, with no account, no network permission and no data collection. The store copy and answers are in [`store/play/listing.md`](store/play/listing.md).

## What is ready in the repository

- **Signed AAB build.** `./gradlew :apps:android:bundleRelease` writes `apps/android/build/outputs/bundle/release/android-release.aab`. The Release workflow builds it with the release key and uploads `kui-showcase-<version>-android.aab` next to the APK on the GitHub release.
- **Manifest.** `allowBackup="false"`, no dangerous permissions, no `INTERNET`, no ads or analytics SDKs, no login.
- **Privacy policy.** https://kui.tszones.com/privacy/app, source in `apps/docs/src/routes/privacy/app.tsx`.
- **Store graphics.** `store/play/icon-512.png`, `store/play/feature-graphic-1024x500.png`, and eight 1080 × 1920 screenshots in `store/play/screenshots/`, all captured from the release APK.
- **Listing text and declarations.** `store/play/listing.md`.

## What only the owner can do

1. **Register a Google Play Console account** at https://play.google.com/console — a one-time US$25 fee, plus identity verification. Decide whether the account is personal or an organisation:
   - Personal accounts created after 13 November 2023 must run a closed test with at least 12 testers for 14 continuous days before they can apply for production access.
   - Organisation accounts need a D-U-N-S number and do not have the 12-tester requirement.
2. **Create the app** in Play Console: name `Kui`, default language English (United States), App, Free. Accept the developer programme policies and the US export laws declaration.
3. **Enrol in Play App Signing** when asked. The repository's release key becomes the upload key; Google generates and holds the app signing key. Keep the keystore and its password safe (they are in the internal signing folder and in the repository's `ANDROID_KEYSTORE_BASE64` / `ANDROID_KEYSTORE_PASSWORD` secrets). The upload key certificate SHA-256 is `15b2e284adb9888400a9395f9079a1d37c9db09c3a63e4e8a15ad6659a031654`; the certificate shown in Play Console after enrolment will be Google's app signing key, which is expected.
4. **Upload the first AAB** to Internal testing (see below), add your email as a tester, and install from the opt-in link to confirm Play App Signing works.
5. **Fill the store listing and App content** from `store/play/listing.md`, then promote to Production and send for review.

## Play Console checklist

### Store listing

- [ ] App name: `Kui – Compose UI components`
- [ ] Short description: `Try 56 Compose UI components and complete screens on Android.`
- [ ] Full description: copy from `store/play/listing.md`
- [ ] App icon: `store/play/icon-512.png` (512 × 512, opaque PNG)
- [ ] Feature graphic: `store/play/feature-graphic-1024x500.png` (1024 × 500, opaque PNG)
- [ ] Phone screenshots: `store/play/screenshots/phone-01-home.png` … `phone-08-settings-dark.png` (8 files, 1080 × 1920)
- [ ] Category: Tools (alternative: Art & Design)
- [ ] Tags: up to five, suggested Developer tools, Design, Productivity, Education
- [ ] Contact email: support@tszones.com
- [ ] Website: https://kui.tszones.com
- [ ] Privacy policy: https://kui.tszones.com/privacy/app

### App content

- [ ] Privacy policy: yes, the URL above
- [ ] App access: all functionality is available without special access; the Sign in and Members pages are local UI demonstrations, not real accounts
- [ ] Ads: no ads
- [ ] Content rating: complete the IARC questionnaire with No to every content question; expect Everyone / PEGI 3 / IARC 3+
- [ ] Target audience: 13–15, 16–17, 18 and over; no group under 13; not in the Families programme
- [ ] Data safety: **No data collected**, **No data shared**; no data types selected; privacy policy URL above
- [ ] Government app: no
- [ ] Financial features: none
- [ ] Health: no
- [ ] News: no

### First release

- [ ] Get the AAB: download `kui-showcase-<version>-android.aab` from the GitHub release, or build it locally with the release key:

  ```bash
  export ANDROID_KEYSTORE=/path/to/kui-showcase.p12
  export ANDROID_KEYSTORE_PASSWORD="$(cat /path/to/password-file)"
  ./gradlew :apps:android:bundleRelease
  # apps/android/build/outputs/bundle/release/android-release.aab
  ```

  Without `ANDROID_KEYSTORE` the build is signed with the debug key and Play rejects it.
- [ ] Testing → Internal testing → Create new release → upload the AAB → add testers → roll out.
- [ ] Install from the opt-in link on a phone or emulator and open Home, a component page, Sign in and Settings.
- [ ] If the account is personal and was created after 13 November 2023: run Closed testing with at least 12 testers for 14 days, then apply for production access.
- [ ] Promote the release to Production and send it for review.

### Every later release

- [ ] Raise `version` in `tooling/cli/package.json` and add the entry to `CHANGELOG.md`.
- [ ] Run the Release workflow (`gh workflow run release.yml`). It builds the APK and the AAB and attaches both to the GitHub release.
- [ ] Upload the new `kui-showcase-<version>-android.aab` to Play Console (Production → Create new release). The versionCode comes from the version name (`0.9.0` → 900, `0.10.0` → 1000) and must be higher than the last upload.
- [ ] Update the release notes in Play Console (500 characters at most).
- [ ] If the privacy policy, data handling or permissions change, update `apps/docs/src/routes/privacy/app.tsx` and the Data safety answers before uploading.

Uploading by hand is enough for now. The Play Developer API (a service account with Play Console permissions, or a tool such as Gradle Play Publisher) can automate the upload later.

## Checks before uploading a build

```bash
./gradlew :apps:android:assembleRelease :apps:android:bundleRelease :apps:mobile:jvmTest
```

- `bundletool validate --bundle=apps/android/build/outputs/bundle/release/android-release.aab`
- `apksigner verify --print-certs apps/android/build/outputs/apk/release/android-release.apk` — the SHA-256 must be `15b2e284adb9888400a9395f9079a1d37c9db09c3a63e4e8a15ad6659a031654` when built with the release key.
- `aapt2 dump permissions apps/android/build/outputs/apk/release/android-release.apk` — only `com.tszones.kui.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, no `INTERNET` or other permissions.
- `bundletool dump manifest --bundle=… --xpath=/manifest/application/@android:allowBackup` — `false`.
- Install the release APK (or the APKs generated from the AAB with `bundletool build-apks`) on an emulator and open Home, Button, Date Picker, Toast, Sign in, Members and Settings. The Release workflow does this on API 24 and 36 for the APK.
- `curl -sI https://kui.tszones.com/privacy/app` — HTTP 200.

## Still to do after the first upload

- Visual polish of the feature graphic and screenshots if wanted; the current set is clean but minimal.
- Optional 7-inch and 10-inch tablet screenshots.
- Optional automation of AAB uploads with the Play Developer API.
- A Play Console "What's new" entry for every release.
