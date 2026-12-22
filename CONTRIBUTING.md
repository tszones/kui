# Contributing

## Setup

You need JDK 17 and Bun 1.4.3. `mise.toml` pins Bun; the Gradle wrapper is checked in. Building the Android target also needs an Android SDK with platform 37.2, because Compose 1.13.0 requires API 37.1 or later to compile against.

Turn on the pre-commit hook once per clone. It checks that `registry/` matches `core/ui`:

```bash
git config core.hooksPath .githooks
```

## Checks

```bash
bun run check            # everything below
bun run check:registry   # registry/ matches core/ui
bun run registry:build   # the registry builds into valid static JSON
bun run check:kotlin     # JVM tests, and the Showcase compiles
bun run check:cli        # CLI tests; these need node and npm on PATH
```

Other targets, which `check` does not cover. CI builds the Android ones:

```bash
./gradlew :core:ui:compileAndroidMain
./gradlew :core:ui:compileKotlinIosArm64
./gradlew :apps:android:assembleRelease    # minified, signed with your debug key
```

### CI

| Workflow | Runs | What |
| --- | --- | --- |
| [CI](.github/workflows/ci.yml) | Every pull request, and `main` | Everything in `bun run check`, the documentation site, and the Android app on Linux; the JVM and CLI tests on Windows |
| [Platforms](.github/workflows/platforms.yml) | `main`, or by hand on a branch | The JVM and CLI tests on macOS; `commonTest` on an iOS simulator and on Android emulators (API 24 and 36) |

In a pull request, wait for `CI passed`. Jobs that a change cannot affect are skipped. Platforms is not part of it, because its machines can take long to arrive, but fix it when it fails. It runs in a pull request that is not a draft, and only for these changes:

- `core/ui/src`: the emulator with API 24
- the CLI, Gradle files, or code for one platform: macOS

Start the rest by hand when you need it:

```bash
gh workflow run platforms.yml --ref <branch>               # everything
gh workflow run platforms.yml --ref <branch> -f run=ios    # or android, macos
```

The project shares 20 machines, 5 of them Macs. So only the newest commit of a branch is checked: a new run replaces the one before it, also when one was started by hand and the other by a push, and closing a pull request stops its runs. On `main` a run that has started is finished first. CI runs there only the jobs that the pull request skipped, because the commit is the same one. When you add a Gradle target or a check, add it to a workflow too, and use macOS only for what needs it.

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
3. Run `bun run registry:sync`, then `bun run check`.
4. Look at it in light and dark with `./gradlew :apps:showcase:run`. For touch, the on-screen keyboard, or large system fonts, use `./gradlew :apps:android:installDebug`.

## Add a component

1. Create it under `core/ui/src/commonMain/kotlin/dev/kui/components/<name>/`, with tests. The directory name has no hyphens.
2. Add an item to `registry/registry.json`. List its files, its Gradle modules in `dependencies`, and the items it builds on in `registryDependencies`.
3. Run `bun run registry:sync`.
4. Show it in `apps/showcase`, and add a line with its examples to `Catalog.kt` in `apps/mobile`.
5. Add its documentation page. [apps/docs/README.md](apps/docs/README.md) has the steps.
6. Run `bun run check`.

## Release

The site and the registry go live when a change reaches `main`. Only the CLI needs a release.

1. Raise `version` in `tooling/cli/package.json` in a pull request.
2. On `main`, run the [Release](.github/workflows/release.yml) workflow: `gh workflow run release.yml`.

It publishes `kui-kt` to npm, and creates the GitHub release `v<version>` with the Showcase app for Windows, macOS, Linux, and Android. Each desktop app has to start before it is uploaded, except as noted below. The Android app has to update an older version, start, and open its main pages on emulators with API 24 and 36; the screenshots are in the `android-screenshots` artifact. The release is published only when all five files are there. GitHub is often short of Macs with Apple silicon. An Intel Mac then makes that app from the ready-made arm64 parts (`.github/scripts/macos-arm64.sh`), and checks its binaries and signature, but cannot start it. A version that is already on npm is not published again, and the files of an existing release are replaced, so the workflow can be run again after a failure. If CI has not passed on `main` with this commit, it runs first. `-f npm=false` or `-f github=false` leaves out one half. On a branch it does everything except publish.

npm accepts the workflow itself instead of a token ([trusted publishing](https://docs.npmjs.com/trusted-publishers)) and adds provenance. The package settings on npm name the repository and `release.yml`, so renaming that file breaks publishing.

## Rules

- Components use Compose Runtime, Foundation, UI, and Animation. No Material or Material 3.
- Component source stays in `commonMain`, without `expect` / `actual`. The registry installs only `.kt` files.
- Use Bun for JavaScript and TypeScript. `apps/docs` has its own `package.json` and lockfile and is not part of a workspace.
- The React previews in `apps/docs` imitate the Kotlin components. When they disagree, the Kotlin source is right.
- State only what you have run. If something was only compiled, say so.

Commit titles look like `feat(input): add a clear button`. Say why in the body, and list what you ran to check it.
