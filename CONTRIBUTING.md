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

Other targets, which `check` does not cover. CI compiles the Android one:

```bash
./gradlew :core:ui:compileAndroidMain
./gradlew :core:ui:compileKotlinIosArm64
./gradlew :apps:android:assembleRelease    # minified, signed with the debug key
```

### CI

Every pull request to `main` runs these checks on Linux, and `CI passed` is the result to look at. The Kotlin and documentation site jobs are skipped when a change cannot affect them. On `main` everything runs. When you add a Gradle target or a check, add it to [ci.yml](.github/workflows/ci.yml) too.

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

## Rules

- Components use Compose Runtime, Foundation, UI, and Animation. No Material or Material 3.
- Component source stays in `commonMain`, without `expect` / `actual`. The registry installs only `.kt` files.
- Use Bun for JavaScript and TypeScript. `apps/docs` has its own `package.json` and lockfile and is not part of a workspace.
- The React previews in `apps/docs` imitate the Kotlin components. When they disagree, the Kotlin source is right.
- State only what you have run. If something was only compiled, say so.

Commit titles look like `feat(input): add a clear button`. Say why in the body, and list what you ran to check it.
