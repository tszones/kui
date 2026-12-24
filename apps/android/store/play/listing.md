# Google Play listing

Everything needed to publish the Kui showcase app (`com.tszones.kui`) on Google Play. The step-by-step checklist for the Play Console is in [`../../PLAY.md`](../../PLAY.md).

## App identity

| Field | Value |
| --- | --- |
| App name | Kui |
| Package name | `com.tszones.kui` |
| Default language | English (United States) |
| App or game | App |
| Free or paid | Free |
| Category | **Tools** (Play has no Developer tools category; Art & Design is the closest alternative if Tools does not fit) |
| Tags | Pick up to five in the Console; suggested: Developer tools, Design, Productivity, Education |
| Contact email | support@tszones.com |
| Website | https://kui.tszones.com |
| Privacy policy | https://kui.tszones.com/privacy/app |
| Version | 0.9.0 (versionCode 900) for the first upload; the version follows `tooling/cli/package.json` |

## Store listing text

### Title (max 30 characters)

```
Kui – Compose UI components
```

### Short description (max 80 characters)

```
Try 56 Compose UI components and complete screens on Android.
```

### Full description (max 4000 characters)

```
Kui is a set of Compose Multiplatform UI components that you copy into your project as source. This app shows every component and complete screens on a real Android device, so you can try them before you install them.

What is inside:
- All 56 components, from Button, Input and Select to Calendar, Date Picker, Tabs, Toast and Table.
- Complete screens: Sign in, Settings and Members, plus screens you can add to your app.
- Light and dark themes, following the system or chosen by hand.
- Touch-sized controls, large system fonts and right-to-left layouts.
- No Material dependency: the components use Compose Runtime, Foundation, UI and Animation only.

Everything runs on the device. The app has no account, no network permission and collects no data.

The components are open source under the MIT license. Documentation, the CLI and the source are at https://kui.tszones.com and https://github.com/tszones/kui.

The Sign in and Members pages are demonstrations with sample data. They do not connect to any service.
```

### Release notes for the first upload (max 500 characters)

```
First release: all 56 Kui components and complete screens, in light and dark themes. No account, no network permission, no data collected.
```

## Graphics

All files are in this directory and are ready to upload as they are.

| Play Console field | File | Size | Notes |
| --- | --- | --- | --- |
| App icon | `icon-512.png` | 512 × 512, 24-bit PNG, no alpha | The K mark on the `#18181B` background, from the adaptive icon |
| Feature graphic | `feature-graphic-1024x500.png` | 1024 × 500, 24-bit PNG, no alpha | Minimal first version: K mark, wordmark, "Compose UI components", and a real Sign in screenshot. Visual polish can come later |
| Phone screenshots | `screenshots/phone-01-home.png` … `phone-08-settings-dark.png` | 1080 × 1920, 24-bit PNG, no alpha | 8 screenshots, captured from the release APK on an API 35 emulator (Pixel 7 profile) |

Screenshot order:

1. `phone-01-home.png` — home, the component list
2. `phone-02-button.png` — Button variants
3. `phone-03-date-picker.png` — Date Picker, open
4. `phone-04-tabs.png` — Tabs
5. `phone-05-sign-in.png` — Sign in screen
6. `phone-06-members.png` — Members screen
7. `phone-07-settings.png` — Settings screen, light theme
8. `phone-08-settings-dark.png` — Settings screen, dark theme

The screenshots use Android's demo status bar (9:30, full battery, Wi-Fi) so no real device state appears. They were captured at a 1080 × 1920 logical size (`adb shell wm size 1080x1920`) so the aspect ratio is 9:16, which Play accepts; the app itself is edge-to-edge and adapts to any size.

Not included yet: 7-inch and 10-inch tablet screenshots (optional), and a 512 × 512 icon with a transparent background is not needed because Play requires an opaque icon.

## App content answers

### Privacy policy

Yes: `https://kui.tszones.com/privacy/app`. The page applies only to the Kui Android app (`com.tszones.kui`), not to the website or the CLI.

### Data safety

| Question | Answer |
| --- | --- |
| Does your app collect or share any of the required user data types? | **No** |
| Data types collected | None |
| Data types shared | None |
| Is all user data encrypted in transit? | Not applicable — no data is collected or transmitted |
| Do you provide a way for users to request that their data is deleted? | Not applicable — no data is collected |
| Does your app have a privacy policy? | Yes, the URL above |

The Data safety summary on the listing should read **No data collected** and **No data shared**. This matches the app: no analytics, crash reporting or advertising SDKs, no network permission, no account. The only stored value is the chosen appearance (Light, Dark, System) in private app storage, which is not backed up (`allowBackup="false"`) and is removed on uninstall.

### Permissions

The app declares no Android permissions and asks for none at runtime. `aapt2 dump permissions` shows only `com.tszones.kui.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, an app-internal signature-level permission added by AndroidX to protect its own broadcast receivers. No permission declaration forms are needed in the Console.

### App access

**All functionality is available without special access.** The Sign in and Members pages are UI demonstrations; they accept any input locally and connect to no service. There is no real login.

### Ads

**No ads.** The app contains no advertising SDK or ad units.

### Content rating

Complete the IARC questionnaire with **No** for every content question (violence, sexuality, language, controlled substances, gambling, user-generated content, sharing location or personal information, digital purchases). Expected result: Everyone / PEGI 3 / IARC 3+ — confirm the rating shown in the Console.

### Target audience

Select **13–15, 16–17 and 18 and over** (13+), and do not select any group under 13. The app is a developer showcase, not designed for children, and is not enrolled in the Families programme.

### Other declarations

- Government app: No
- Financial features: None
- Health: No
- News app: No

## Publishing steps

1. **Internal testing first.** In Play Console, open Testing → Internal testing → Create new release, upload `kui-showcase-<version>-android.aab`, add your own email as a tester, and install from the opt-in link. This checks Play App Signing and the store listing before anyone else sees it.
2. **Closed testing if needed.** Personal developer accounts created after 13 November 2023 must run a closed test with at least 12 testers for 14 continuous days before applying for production access. Organisation accounts do not have this requirement. Check which type the account is.
3. **Production.** Complete every section under "App content" and "Store presence", then Promote the release to Production and send it for review. Reviews usually take a few days.
4. **Later versions.** Raise `version` in `tooling/cli/package.json`, run the Release workflow, and upload the new `kui-showcase-<version>-android.aab` to Play Console. The versionCode is derived from the version name (`0.9.0` → 900, `0.10.0` → 1000) and must increase with every upload. Uploading by hand is fine for now; the Play Developer API can replace it later.

## Signing

- The AAB is signed with the repository's release key (`ANDROID_KEYSTORE*` secrets in the Release workflow), the same key as the APK. Its certificate SHA-256 is `15b2e284adb9888400a9395f9079a1d37c9db09c3a63e4e8a15ad6659a031654`.
- New apps on Play must use **Play App Signing**. The release key becomes the **upload key**: Google keeps the app signing key and re-signs the APKs delivered to devices. The certificate shown in Play Console will therefore differ from the upload key fingerprint above; that is expected.
- Keep the upload key safe. If it is lost, request an upload key reset in Play Console; if the app signing key is lost, Google can reset it through Play App Signing support.
- A local build without `ANDROID_KEYSTORE` is signed with the debug key and cannot be uploaded to Play. Build the upload bundle with the release key, or download the AAB from the GitHub release.
