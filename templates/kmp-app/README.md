# Kui Starter

A Compose Multiplatform app for Android and the desktop (Linux, Windows, and macOS) in one module, with
Kui components already installed, and a GitHub Actions workflow that builds native desktop
installers and an Android APK and publishes a release.

## What is inside

| Path | Contents |
| --- | --- |
| `composeApp/src/commonMain` | `App.kt`, the UI that all platforms share, and the Kui components in `ui/` |
| `composeApp/src/androidMain` | `MainActivity.kt`, the manifest, and the app name |
| `composeApp/src/desktopMain` | `Main.kt`, the desktop window |
| `kui.json`, `.kui/` | Where the Kui CLI puts components, and what it installed. Commit both |
| `.github/workflows/release.yml` | Builds the desktop installers and the Android APK, and uploads them to a GitHub release |

## Requirements

- JDK 17 (`java -version`). The Gradle wrapper is in the folder and downloads Gradle 8.13 for you.
- For the Android build, an Android SDK with platform 35 and build tools 35.0.0, with `ANDROID_HOME`
  (or `local.properties`) pointing at it.
- For the Linux `.deb` locally, `dpkg-deb` and `fakeroot` (`dpkg-dev` and `fakeroot`).
- For the Windows `.msi` locally, the WiX Toolset with `candle.exe` and `light.exe` on `PATH`. The
  release workflow installs it if the runner has none.
- Node 20 or later, only to run the Kui CLI.

## Copy the folder

From a clone of the Kui repository:

```bash
git clone --depth 1 https://github.com/tszones/kui.git
cp -r kui/templates/kmp-app my-app
cd my-app
```

There is nothing else to remove: the folder does not point at the Kui repository, and the Kui source it
uses is already in `composeApp/src/commonMain/kotlin/dev/kui/starter/ui`.

## Run it

Desktop:

```bash
./gradlew :composeApp:run
```

On a machine without a display, as on a server or over SSH, run it under a virtual display:

```bash
xvfb-run -a ./gradlew :composeApp:run
```

Android, on a connected phone or emulator:

```bash
./gradlew :composeApp:installDebug
```

To build the APK without a device:

```bash
./gradlew :composeApp:assembleDebug
# composeApp/build/outputs/apk/debug/composeApp-debug.apk
```

To build the native installer for the machine you are on:

```bash
./gradlew :composeApp:packageReleaseDistributionForCurrentOS
# composeApp/build/compose/binaries/main-release/{deb,msi,dmg}/
```

The installer bundles a Java 17 runtime and does not need Java installed to run.

## Components

`theme`, `button`, `text`, and `spinner` are installed, and `App.kt` uses them. Run these in the
project root, the directory with `settings.gradle.kts`:

```bash
npx kui-kt@latest add card input     # copies the component and everything it needs
npx kui-kt@latest diff               # shows what has an update and what you changed
npx kui-kt@latest update             # merges new versions into your files
```

The components are your source from now on: change them as you like, and `update` merges around your
changes. `kui.json` and `.kui/` hold the package, the folders, and the checksums that the CLI works
from, so commit both. A full list of commands is in the [CLI reference](https://kui.tszones.com/docs/cli).

## Rename the app

The placeholder package is `dev.kui.starter`. To make it `com.example.app`:

1. In `composeApp/build.gradle.kts`, change `namespace`, `applicationId`, and the package in
   `mainClass = "dev.kui.starter.MainKt"`.
2. Move each `composeApp/src/*/kotlin/dev/kui/starter` folder to `com/example/app`, then replace the
   package in the sources and in `kui.json`:

   ```bash
   grep -rl 'dev.kui.starter' composeApp/src kui.json | xargs sed -i 's/dev\.kui\.starter/com.example.app/g'
   ```

   On macOS, `sed -i ''` takes the suffix as an argument of its own. That also sets `package` and
   `sourceDir` in `kui.json` to the new place, and a rename done this way still shows as unmodified in
   `npx kui-kt@latest diff`.

The app name comes from `rootProject.name` in `settings.gradle.kts`, `packageName`, the menu group,
dock name, and Linux package name in `nativeDistributions` in `composeApp/build.gradle.kts`,
`app_name` in `composeApp/src/androidMain/res/values/strings.xml`, the window title in `Main.kt`,
and `APP_NAME` in the release workflow. Also change `macOS.bundleID`, `linux.packageName`, the
`debMaintainer` email, `vendor`, `copyright`, and `windows.upgradeUuid` in `nativeDistributions`:
Windows treats a new UUID as a new product.

## Version

`appVersion` in `composeApp/build.gradle.kts` is the one line that carries the version: it sets the
APK's `versionName`, the installer version, and the names of the files a release uploads. Use the
same number for the git tag.

Compose Desktop rejects a macOS bundle version whose major number is 0, so the `macOS` block sets the
bundle version to `1.0.0` for this 0.1.0 template while the release filenames, the APK, and the Linux
and Windows packages use `appVersion`. Update `macOS.packageVersion` and `macOS.packageBuildVersion`
when you change the version.

## Release

Push a tag:

```bash
git tag v0.1.0
git push origin v0.1.0
```

Or start the Release workflow by hand: **Actions**, **Release**, **Run workflow**. Name a tag to build
and upload to that release, or leave the field empty to build and keep the files as workflow artifacts.

The run makes these files and attaches them to the GitHub release of the tag, with a `SHA256SUMS` file
that covers all five:

| File | Runs on |
| --- | --- |
| `KuiStarter-0.1.0-linux-x64.deb` | Linux, x86-64 |
| `KuiStarter-0.1.0-windows-x64.msi` | Windows, x86-64 |
| `KuiStarter-0.1.0-macos-x64.dmg` | macOS, Intel |
| `KuiStarter-0.1.0-macos-arm64.dmg` | macOS, Apple silicon |
| `KuiStarter-0.1.0-android-debug.apk` | Android 7 and later |

Each desktop file is a native installer built by `:composeApp:packageReleaseDistributionForCurrentOS`.
It bundles a Java 17 runtime and the app, so it runs without a separate Java installation:

- **Linux:** `sudo apt install ./KuiStarter-0.1.0-linux-x64.deb` (or
  `sudo dpkg -i KuiStarter-0.1.0-linux-x64.deb`; if dependencies are missing, run
  `sudo apt-get -f install`), then launch KuiStarter from the applications menu.
- **Windows:** open the `.msi` and follow the installer. It installs for the current user, needs no
  administrator rights, and adds KuiStarter to the Start menu.
- **macOS:** open the `.dmg`, drag KuiStarter to Applications, and launch it.
- **Android:** `adb install -r -t KuiStarter-0.1.0-android-debug.apk`.

### Unsigned installers

The desktop installers are **unsigned and not notarized**. There is no Apple Developer ID signature
or notarization, no Windows Authenticode certificate, and no signed Linux repository.

- **macOS:** Gatekeeper blocks the first launch. Right-click KuiStarter and choose **Open**, or allow
  it under System Settings → Privacy & Security → Open Anyway. If needed, run
  `xattr -dr com.apple.quarantine /Applications/KuiStarter.app`.
- **Windows:** SmartScreen may show "Windows protected your PC". Choose **More info** →
  **Run anyway**.
- **Linux:** the `.deb` is not from a signed repository; `apt install` may ask for confirmation.
  After a plain `dpkg -i`, run `sudo apt-get -f install` if dependencies are missing.

The machines are GitHub-hosted. They are listed in the `matrix` of the `desktop` job, which you can
edit:

| Label | Machine |
| --- | --- |
| `ubuntu-latest` | Linux, x86-64 |
| `windows-latest` | Windows, x86-64 |
| `macos-26-intel` | macOS, Intel |
| `macos-15` | macOS, Apple silicon |

GitHub is sometimes short of Apple silicon and leaves that job in the queue, so the matrix uses
`macos-15` for arm64; `macos-26` is also Apple silicon if you prefer it. Each job checks `uname -m`
first, so a label that names the other architecture fails at once instead of building an installer
labelled wrong.

The APK is signed with the debug key, so it installs on your own phone but is not a store release. For
one signed with your own key, add a keystore to the repository secrets and a `signingConfigs` block in
`composeApp/build.gradle.kts`, then build `assembleRelease`. Only the `release` job asks for
`contents: write`; the build jobs can only read the repository, and no secret is needed to run it.

The template was built, run, and packaged with these versions on Linux x64: the `.deb` was checked
with `dpkg-deb` and its extracted launcher started under Xvfb. The Windows `.msi` and macOS `.dmg`
installers are built by CI on matching GitHub runners and have not been installed or launched on real
Windows or macOS hardware.

## Versions

| Tool | Version |
| --- | --- |
| Kotlin | 2.3.10 |
| Compose Multiplatform | 1.10.1 |
| Android Gradle Plugin | 8.13.0 |
| Gradle | 8.13 |
| `compileSdk` / `targetSdk` | 35 |
| `minSdk` | 24 |
| JDK | 17 |

Kui components need Compose 1.10.0 for dialogs, menus, and popovers, and 1.8.0 for everything else;
[the supported versions](https://kui.tszones.com/docs/installation#supported-versions) lists what each
one needs. The Android application is on AGP 8.13.0, which builds this application module next to the
Kotlin Multiplatform plugin; the template was built, run, and packaged with exactly these versions.
