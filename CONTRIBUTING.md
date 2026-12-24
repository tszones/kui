# Contributing

## Setup

You need JDK 17 and Bun 1.4.3. `mise.toml` pins Bun; the Gradle wrapper is checked in. Building the Android target also needs an Android SDK with platform 37.2, because Compose 1.13.0 requires API 37.1 or later to compile against.

Turn on the pre-commit hook once per clone. It checks that `registry/` matches `core/ui`:

```bash
git config core.hooksPath .githooks
```

## Checks

```bash
bun run harness:changed  # the branch and local edits, including untracked files
bun run check            # everything below
bun run check:registry   # registry/ matches core/ui
bun run registry:build   # the registry builds into valid static JSON
bun run check:kotlin     # JVM and screenshot tests, and the Showcase compiles
bun run check:cli        # CLI tests; these need node and npm on PATH
```

Fetch `origin/main` first or use `bun run harness:changed --base <ref>`. The comparison starts at the merge base and prints its commit and the number of paths. A missing base fails. On pull requests `--pr` compares the test merge with its first parent. The site job runs the same rules, then the full registry and CLI checks in their existing steps. Locally, changes to source, the registry, CLI or starter select the relevant sync and installation tests, including conflicts with local edits. No Gradle build runs in this command. Run `bun test tooling/harness` to test the checker itself.

The [source checks](tooling/harness/rules.ts) compare occurrences per file with the base. They flag known platform references in `commonMain`, Material and private imports in copied source, fixed component colors (hex and named hues), new dependencies outside the four Compose modules and missing registry files or dependencies. A manifest change also checks consumers that did not change. Use `LocalKuiColors.current` or a caller parameter for a component, and put palette values in the theme. Keep platform implementations in their source sets and app integrations in hosts.

Computed colors, symbols inside string templates and dynamic build logic need review. New effects prompt a check of keys, cancellation and cleanup. Only four of the 109 common component files exceeded 500 lines when this check was added, so growth past that size prompts a review of layout and state helpers. These prompts never fail the build. Use the compiler, device and compatibility tests for actual target support and rendering.

The CLI tests also read `templates/kmp-app` as a user's project: its Kui files must be what the registry has now, and the CLI must find its module, package, and Gradle setup without being told. After changing a component that the template installs, run `npx kui-kt@latest update` in `templates/kmp-app`, or `cd templates/kmp-app && bun ../../tooling/cli/src/index.ts update` from the clone.

Other targets, which `check` does not cover. CI builds the Android ones:

```bash
./gradlew :core:ui:compileAndroidMain
./gradlew :core:ui:compileKotlinIosArm64
./gradlew :apps:android:assembleRelease    # minified, signed with your debug key
bun run docs:build       # needs `bun run docs:install` once; also compiles the examples to WebAssembly
```

### CI

| Workflow | Runs | What |
| --- | --- | --- |
| [CI](.github/workflows/ci.yml) | Every pull request, and `main` | Two jobs on Linux: the registry, the CLI, and the documentation site in one; everything in Kotlin and the Android app in the other. Together they are `bun run check` and more |
| [Platforms](.github/workflows/platforms.yml) | `main` every two hours, or by hand on a branch | The JVM and CLI tests on macOS and Windows; `commonTest` on Android emulators (API 24 and 36) |
| [iOS](.github/workflows/ios.yml) | `main` every two hours, or by hand on a branch | `commonTest` on an iOS simulator. When GitHub has no Mac for it, the run ends as cancelled without a step; start it again |
| [Older Compose](.github/workflows/compat.yml) | `main` every two hours, or by hand on a branch | Every component on its own with each older Compose version, compiled for the JVM and Android and tested on the JVM. See [tooling/compat](tooling/compat/README.md) |
| [Windows](.github/workflows/windows.yml) | Pull requests that change `jvmMain` | The JVM tests on Windows |
| [Window](.github/workflows/window.yml) | By hand on a branch | Real windows on Windows, macOS, and Linux, used with a real pointer |
| [Try on Android](.github/workflows/try-on-android.yml) | By hand | Operates the Showcase app on an emulator with a script, and keeps the screenshots and recordings. For what a test cannot judge. [`phone.py`](.github/scripts/phone.py) has the actions |
| [Gradle](.github/workflows/gradle.yml) | By hand on a commit | Any Gradle task on Linux, Windows, or macOS, when your computer is busy or has another system. Its artifact has the output and the test results |

A draft runs nothing, so mark a pull request as ready when it should be checked. Of pull requests that build on each other, keep all but the lowest one as drafts until it is merged: they contain its changes, which would be checked once for each. Wait until every check has passed. A pull request has at most these jobs, which all start at once:

- `Site, registry, and CLI` and `Kotlin and Android`. Each finds out what the change can affect, and does only that.
- An emulator with API 24, for the tests of the components it changes. All tests run when it changes the theme, `overlay`, `modal`, the helpers of the tests, or the Gradle files. [device-tests.ts](tooling/device-tests.ts) decides. A class of tests that hangs is stopped after five minutes, and the job says which test it was in.
- One older Compose version: the oldest that a component it changes works with.
- Windows, only for `jvmMain`.

Everything else runs on `main` every two hours. Fix what fails there too.

Start the rest by hand when you need it, for example before a change to what every component uses:

```bash
gh workflow run platforms.yml --ref <branch>               # everything
gh workflow run platforms.yml --ref <branch> -f run=macos  # or android, windows
gh workflow run ios.yml --ref <branch>
gh workflow run compat.yml --ref <branch>
```

The project shares 20 machines, 5 of them Macs, and uses at most ten. So only the newest commit of a branch is checked: a new run replaces the one before it, also when one was started by hand and the other by a push, and closing a pull request stops its runs. Do not split a job in two to make it faster: each job waits for a machine of its own.

On `main` one round of CI runs at a time, and only the newest commit waits behind it. That round tests everything since the last one that passed, so a commit in between shows as cancelled and is still tested. When a pull request has passed with the very commit that reaches `main`, its jobs do not run again. The site is deployed from the build that CI has made. The other workflows look at `main` every two hours, and run when something they test has changed since their last scheduled run. Whoever changed it repairs what fails there. When you add a Gradle target or a check, add it to a workflow too, and use macOS only for what needs it.

The run page of each job on a device or another system shows how many tests ran. To run the device tests yourself:

```bash
./gradlew :core:ui:iosSimulatorArm64Test        # on a Mac with Apple silicon
./gradlew :core:ui:connectedAndroidDeviceTest   # on a connected device or emulator
```

Tests in `commonTest` run on all of these. Use the helpers in `TestPlatform.kt` and `TestPixels.kt` for screenshots, keyboard focus, and shortcuts, and do not assume that a dp is a pixel.

`main` moves only by fast-forward, so rebase on it before your change goes in.

To try the CLI from source, run `bun <clone>/tooling/cli/src/index.ts` in another project. It installs from the `registry/` of the clone. [docs/cli.md](docs/cli.md) has the details.

## Change a component

1. Edit it in `core/ui/src/commonMain/kotlin/dev/kui/`, never in `registry/`.
2. Add or update its tests in `core/ui/src/commonTest`.
3. If it should look different, run `./gradlew :examples:recordScreenshots` and look at what changed in `examples/screenshots`. See [Screenshots](#screenshots).
4. Run `bun run registry:sync`, then `bun run check`.

## Add a component

Take a component named `DatePicker`. Everything is a new file, so two components that are added at the same time do not conflict.

1. **Component.** Create `core/ui/src/commonMain/kotlin/dev/kui/components/datepicker/KuiDatePicker.kt`, with tests in `core/ui/src/commonTest`. The directory name has no hyphens.
2. **Examples.** Create `examples/src/commonMain/kotlin/dev/kui/examples/DatePicker.kt`:

   ```kotlin
   package dev.kui.examples

   @Composable
   fun DatePickerExample() {
       var date by remember { mutableStateOf<LocalDate?>(null) }
       KuiDatePicker(value = date, onValueChange = { date = it })
   }

   @Composable
   fun DatePickerDisabled() {
       KuiDatePicker(value = null, onValueChange = {}, enabled = false)
   }
   ```

   Every public `@Composable` function without parameters is an example, found by its name. The first one is the main example, which is also the tile on the site. Private functions are helpers. Do not add a theme, a `KuiToaster`, or padding around an example, use sizes in whole `dp`, and use [Lucide](https://lucide.dev/icons) icons as `KuiIcons.<Name>`: `bun run registry:sync` adds the file of each one.
3. **Screenshots.** Run `./gradlew :examples:recordScreenshots` and look at the new files in `examples/screenshots`.
4. **Page.** Copy `apps/docs/content/docs/components/button.mdx` to `date-picker.mdx` and edit it. `<ComponentPreview name="DatePickerExample" />` shows a running example and its source; there is nothing to copy by hand. For something that scrolls, set the height with `height={320}`. When it starts closed, because a card covers the rest of the example or because what opens is still loading, set the height that it needs when it is open with `openHeight={320}`. If the component opens something, see [below](#a-component-that-opens-something). "Usage" starts with the shortest code that uses the component, at most 20 lines besides the imports, which compiles as it is when someone copies it: a composable with its own state and without names that are not defined. Put it in `examples/src/commonMain/kotlin/dev/kui/usage/DatePicker.kt`, where it is compiled, and show it with `<ComponentUsage name="DatePicker" />`. For a component that exists only on desktop, that is `examples/src/jvmMain`. Imports alone are not enough. Code on the page is at most 76 characters wide, so that nobody has to scroll it sideways: put each parameter on its own line. `bun run test` in `apps/docs` checks this, and names the file and the line. Keep the order: preview, Installation, Usage, Examples, API Reference, Source.
5. **Look at it.** `./gradlew :apps:showcase:run` for the desktop, `./gradlew :apps:android:installDebug` for touch, the on-screen keyboard, and large system fonts, and `bun run docs:dev` for the site. Try light and dark, a narrow window, and the keyboard.
6. **Registry.** Create `registry/components/date-picker/item.json`, like the one of `button`: the files, their Gradle modules in `dependencies`, and the items they build on in `registryDependencies`. `bun run registry:sync` then copies the Kotlin files next to it. In the pull request, Older Compose fails and says which `minCompose` to add.
7. Run `bun run check` and `bun run docs:build`.

The sidebar, the overview, search, the registry, both Showcase apps, and the screenshot test pick the new files up by themselves.

#### A component that opens something

The page of a menu, a combobox, or a date picker shows it open from the start, and so do its tile and its screenshots. There is nothing to set for this. When the site is built, the first control of each example is clicked, in windows as wide as phones, tablets, and desktops have, and if something opens, the picture is of that. The running example opens it the same way before it takes over from the picture. For this to work:

- Let the first control of the example be the one that opens it. Text fields do not count, so the button in a date picker is the first. An example without controls can have a context menu, and a tooltip opens when the mouse rests on the first control.
- Let it open at once and look the same every time. What depends on the time or on chance, such as the current day, would change when the example takes over, so give the example a fixed one.
- Leave out `height`. The preview is as high as it needs to be.

An example starts closed when a card would cover the rest of it, as in a form, and when what opens is still loading. Only then does it need an `openHeight` with room for what opens.

When a text field in it takes the keyboard, as in a combobox, the example runs after a click, a tap, or Enter instead of when the mouse is over it. The rest of the page would otherwise lose the keyboard. This too happens by itself.

Look at the page with `bun run docs:dev`, wide and narrow, in light and dark. When you point at the preview or click beside what is open, nothing may move. A click on something in the picture, such as an item of the list, has to choose it.

### Add a screen

A screen is a whole page made from components that are already there, such as `login-01`. See [Screens](docs/architecture.md#screens) for why it is built this way.

1. **Source.** Create `examples/src/commonMain/kotlin/dev/kui/screens/profile01/` with `ProfileState.kt` (the state, the events, and `after`) and `ProfileScreen.kt`. Loading, an error, and nothing to show are part of the state. No requests, and nothing that `add` cannot install.
2. **Preview.** Create `previews/Profile01.kt` next to `screens`, a function `Profile01()` that runs the screen with the data of a real-looking product.
3. **States.** Add the ones that the preview does not start with to `examples/src/jvmTest/kotlin/dev/kui/examples/ScreenStates.kt`, and run `./gradlew :examples:renderScreens`. It draws each one in every window, light and dark, with text at 200%, and right to left, into `examples/build/screens`. Look at all of them.
4. **Tests.** Test `after`, and what someone does on the page, in `examples/src/jvmTest`.
5. **Registry.** Create `registry/screens/profile-01/item.json`, like the one of `login-01`, and run `bun run registry:sync`. The site finds it there.
6. Install it into an empty project with a package of its own and compile that.

### Add a desktop component

`window` is the only one so far. It differs from the steps above:

- The source is in `core/ui/src/jvmMain`, its tests in `core/ui/src/jvmTest`, and `item.json` has `"sourceSet": "desktop"`. The CLI then installs it into the source set for the desktop.
- It has no example in `examples`, because those also run on Android and in the browser. The Showcase for the desktop uses it.
- The pictures on its page are screenshots of real windows, in `apps/docs/public/images`.

A window needs a window manager and a pointer that nobody else uses, so its behavior is not part of `jvmTest`. The [Window](.github/workflows/window.yml) workflow opens one on Windows, macOS, and Linux with three window managers, drags and clicks it, and keeps screenshots:

```bash
gh workflow run window.yml --ref <branch>
```

## Screenshots

`examples/screenshots` has one picture per example: light, dark, text at 200%, and right to left, from top to bottom. An example whose first control opens something, such as a dialog or a toast, is drawn with that open, and so are its preview and its tile on the site. If an example has no control but a context menu, that is open. `./gradlew :examples:jvmTest` draws the examples again and fails when a pixel changed. For each difference, `examples/build/screenshots` then shows the old picture, the new one, and the pixels that differ, side by side. On a pull request, CI attaches them to the run as `jvm-test-report`.

If the change is intended, run `./gradlew :examples:recordScreenshots` and commit the new pictures. The test and the recording need Linux, because text is drawn slightly differently on macOS and Windows; there the test passes without comparing anything. Push instead, and copy the pictures in the folder `new` of `jvm-test-report` to `examples/screenshots`.

## Release

The site and the registry go live when a change reaches `main`. Only the CLI needs a release.

1. In a pull request, raise `version` in `tooling/cli/package.json` and say in [CHANGELOG.md](CHANGELOG.md) what is different for the people who use it.
2. If the release will have the Showcase app, run the tests that a pull request does not run, and merge when they have passed. The version's tag goes on this commit, so what fails here cannot be repaired in the release.

   ```bash
   gh workflow run platforms.yml --ref <branch>
   gh workflow run ios.yml --ref <branch>
   ```

   Repeat iOS if GitHub had no Mac for it. If it still gets none, say in the pull request that iOS is not tested.
3. On `main`, run the [Release](.github/workflows/release.yml) workflow: `gh workflow run release.yml`.

It publishes `kui-kt` to npm, and the Showcase apps for Android first, plus the desktop app for Windows, macOS, and Linux, as the GitHub release `v<version>`. When that version has a tag already, everything is built from the tag, also when `main` has moved on; `-f version=<version>` does that for an older one. Each desktop app has to start before it is uploaded, except as noted below. The Android app has to update an older version, start, and open its main pages on emulators with API 24 and 36; the screenshots are in the `android-screenshots` artifact. The files appear only when all five are there, and only then the release becomes the latest one, because the README links to that. A release that is already there keeps its notes, gets a section about the files, and never keeps half of them. GitHub is often short of Macs with Apple silicon. An Intel Mac then makes that app from the ready-made arm64 parts (`.github/scripts/macos-arm64.sh`), and checks its binaries and signature, but cannot start it. A version that is already on npm is not published again, and files that are on GitHub stay as they are, so the workflow can be run again after a failure. If CI has not passed on `main` with this commit, it runs first; a tag needs that run to exist. `-f npm=false` or `-f github=false` leaves out one half. On a branch it does everything except publish.

The [Release notes](.github/workflows/release-notes.yml) workflow looks once an hour for a version on npm that has no GitHub release, and creates it with the text from `CHANGELOG.md`, tagged at the commit that raised the version. Such a release is not marked as the latest until it has the Showcase app, because `README.md` links to the latest one for the downloads. Start it by hand to not wait: `gh workflow run release-notes.yml`.

npm accepts the workflow itself instead of a token ([trusted publishing](https://docs.npmjs.com/trusted-publishers)) and adds provenance. The package settings on npm name the repository and `release.yml`, so renaming that file breaks publishing.

## Rules

- Components use Compose Runtime, Foundation, UI, and Animation. No Material or Material 3.
- Component source stays in `commonMain`, without `expect` / `actual`. What only makes sense on the desktop goes to `jvmMain`; see [Add a desktop component](#add-a-desktop-component). The registry installs only `.kt` files.
- Use Bun for JavaScript and TypeScript. `apps/docs` has its own `package.json` and lockfile and is not part of a workspace.
- The home page demo in `apps/docs` imitates some components in React. When they disagree, the Kotlin source is right.
- State only what you have run. If something was only compiled, say so.

Commit titles look like `feat(input): add a clear button`. Say why in the body, and list what you ran to check it.
