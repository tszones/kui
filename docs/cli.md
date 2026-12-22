# kui CLI

TypeScript CLI for installing Kui source into a multiplatform, Android, or desktop project that uses Compose. It runs as a Bun script from this repository or as a single Node >= 20 / Bun-compatible bundled file (`dist/index.js`, shebang `#!/usr/bin/env node`).

## Running from the repository

```bash
bun tooling/cli/src/index.ts help
bun tooling/cli/src/index.ts list
bun tooling/cli/src/index.ts add button --source-dir src/commonMain/kotlin --package com.example.app
bun tooling/cli/src/index.ts add card --dry-run
bun tooling/cli/src/index.ts add card --registry http://127.0.0.1:8080
```

When run from `tooling/cli/src/index.ts`, the default registry is this repository's `registry/` directory (development mode, no network). The bundled `dist/index.js` defaults to `https://kui.tszones.com/r`. `list` always prints the registry it used; `add` prints it when it is not the default.

## Registry source priority

1. `--registry <url-or-local-dir>`
2. `KUI_REGISTRY` environment variable
3. `registry` field in `kui.json` (optional; relative paths resolve against the project directory)
4. Default: repository `registry/` from source, `https://kui.tszones.com/r` from the bundled package

Remote registries are static directories built by `bun run registry:build` and served at `<base>/index.json` plus `<base>/<name>.json`. Local directories can be either a built artifact directory or this repository's source `registry/` directory. No telemetry and no network requests other than the registry fetches.

## Commands

- `kui add <item...> [--source-dir <dir>] [--package <name>] [--registry <url-or-dir>] [--allow-http] [--dry-run]` fetches each item, recursively resolves `registryDependencies` (deduplicated, cycle-checked, dependency first), and copies files into the project. Without `kui.json` it first works out the same values as `init` and writes them along with the files. With `kui.json`, `--source-dir` and `--package` must agree with it.
- `kui add icon/<name>` adds a single Lucide icon as one Kotlin file, together with `KuiIcon`. An old Lucide name installs the icon that replaced it. A name that does not exist is an error with the closest ones, found by name and by tag.
- `kui add ./logo.svg` converts an SVG file of the project the same way. The icon is named after the file. See [Your own SVG files](#your-own-svg-files).
- `kui add <item...> --dry-run` prints what would be written, skipped, or treated as a conflict, including the package mapping, without changing disk.
- `kui init [--source-dir <dir>] [--package <name>] [--registry <url-or-dir>] [--allow-http]` writes `kui.json` in the current directory and never overwrites an existing file or link. It does not use the network. `--registry` is saved in the file.
- `kui list [--registry <url-or-dir>] [--allow-http]` prints the items in the registry index, and one line for all icons.
- `kui help`, `--help`, `-h` (also after a command) print usage.

Options go after the command. Unknown commands, options, and extra arguments are errors.

Exit codes: `0` on success, `1` on any error or conflict (including `--dry-run` with conflicts).

## Finding the module and package

`gradle.ts` reads the build as text and `detect.ts` picks from it. Nothing is executed, no Gradle file is changed, and nothing is sent anywhere.

- **Build**: the nearest directory with `settings.gradle(.kts)`, going up from the current one. Literal `include` calls and `projectDir` assignments are read. If modules are computed, directories with a build script are searched as well.
- **Kind**: multiplatform with `src/commonMain`, Android with an Android plugin or `src/main/AndroidManifest.xml`, JVM with the Kotlin JVM plugin or `src/main/kotlin`. A multiplatform module with only other source sets, such as a web entry point, is not a candidate.
- **Compose**: the Compose plugins, `buildFeatures { compose = true }`, or an `androidx.compose` import, which covers convention plugins.
- **Choice**: modules with Compose before those without, then multiplatform before the rest. Only modules below the current directory count. One left: used. Several: a numbered question in a terminal, otherwise exit code `1` and one command per module. A question is asked only when stdin and stdout are terminals and `CI` is not set.
- **Source directory**: `src/commonMain/kotlin`, or whichever of `src/main/kotlin` and `src/main/java` has Kotlin files. The package directories are appended unless the existing sources leave them out.
- **Package**: the Android `namespace` when the sources use it, otherwise what their packages have in common, otherwise `namespace`, `applicationId`, `mainClass`, or `group`. If none is there, it is asked for like the module.

`add` without a Gradle project writes nothing unless `--source-dir` and `--package` are given. `init` without one falls back to `composeApp/src/commonMain/kotlin` and says so. When `sourceDir` is not in any module of the build, `add` installs and warns.

Commands in messages start with what the user typed: `npx kui-kt@latest`, `bunx kui-kt@latest`, `pnpm dlx kui-kt@latest`, `npx kui` for a dev dependency, or `kui` (`runner.ts`).

## After an install

`guide.ts` compares the module with what the installed items need, from `minCompose` and `composeVersions` in the registry index, and prints only what is missing:

- Compose, the Compose BOM, or Kotlin when an item needs a newer one, with the names of those items. `compileSdk` and the Android Gradle Plugin when they are too old for the Compose the project has or has to move to. The Compose compiler plugin when the module does not have it. Values that are not written down literally, or in the version catalog or `gradle.properties`, are not checked.
- A block for the end of the build script when Compose Foundation is not declared. It is the only module components need, because it exposes Runtime, UI, and Animation. The version is the project's own if it is new enough, and is left out next to a BOM. A project without Compose gets the newest version that its Kotlin, `compileSdk`, and Android Gradle Plugin allow. Android modules get the `androidx.compose` coordinates.
- Code that uses the requested items, from their `example` in the registry, with imports for this project.

## kui.json

In a new multiplatform project, `kui init` writes:

```json
{
  "style": "neutral",
  "platform": "multiplatform",
  "package": "com.example.app",
  "sourceDir": "shared/src/commonMain/kotlin/com/example/app",
  "componentsDir": "ui/components",
  "themeDir": "ui/theme"
}
```

`package` and `registry` are optional strings; the other five fields must be non-empty strings. The three directories are project-relative and use `/`. Absolute paths, `..`, empty segments, backslashes, and `:` are refused.

## Package rewriting

With `package` set, `add` rewrites every reference in the copied source: package declarations, imports, qualified names, KDoc links, and strings.

| In the registry | In your project | With the config above |
| --- | --- | --- |
| `dev.kui.components.<x>` | `<package>.<componentsDir with dots>.<x>` | `com.example.app.ui.components.<x>` |
| `dev.kui.theme` | `<package>.<themeDir with dots>` | `com.example.app.ui.theme` |

- File locations do not depend on `package`: `KuiCard.kt` goes to `<sourceDir>/ui/components/card/`. Package directories are part of `sourceDir`, as in the example. Leaving them out also works; Kotlin allows omitting the common root package from the directory tree.
- Every segment of `package`, `componentsDir`, and `themeDir` must be a plain Kotlin identifier. Hyphens, leading digits, and hard keywords such as `in` or `object` are refused.
- A `dev.kui` reference outside `components` and `theme` has no destination, so the install stops before writing anything.
- Without `package`, files are copied unchanged and keep `dev.kui.*`.
- Skip and conflict detection compare rewritten content. Adding or changing `package` after installing therefore reports the old files as conflicts. Delete the ones you have not edited and run `add` again, or update them by hand.

## Target path mapping and safety

| Registry target | Destination |
| --- | --- |
| `ui/theme/<rest>` | `<sourceDir>/<themeDir>/<rest>` |
| `ui/components/<rest>` | `<sourceDir>/<componentsDir>/<rest>` |

Registry content is treated as untrusted when deciding where to write:

- A target must be below one of those two roots, use `/`, consist of portable ASCII segments (no `..`, empty segments, drive letters, backslashes, or hidden names), and end in `.kt`. No other file type is installed.
- Existing symbolic links are followed only while they stay inside the project. A link that leaves the project, or a broken link, stops the install.
- Two items that install the same path are refused.

This limits where and what kind of file is written. It does not vouch for the Kotlin code itself: only use registries you trust, and review the copied source like any other change.

## Writes and conflicts

All targets are checked before the first write. New files are staged as `.kui-<uuid>.tmp` next to their target and then renamed. If any step fails, everything written by that run, including a new `kui.json`, is removed and the error says so; anything that could not be removed is listed. A killed process cannot clean up: `.kui-*.tmp` files may remain and can be deleted, and running `add` again completes the install.

Existing files are never overwritten:

- Missing target: written.
- Same content: skipped, and only counted in the output. CRLF and LF line endings count as the same, because Git for Windows checks files out with CRLF by default.
- Different content: left untouched, listed as `conflict`, and the command exits `1`. Other missing files are still written.

## Your own SVG files

`svg.ts` reads the file and writes a Kotlin file with the same shapes and numbers. It is also what makes the Lucide icons, so both look alike. It understands paths, circles, ellipses, rectangles, lines, polygons, groups, solid colors, opacity, and `style` attributes. Everything it would draw wrong is an error, and nothing is written: gradients, patterns, masks, filters, text, `<style>`, `<use>`, dashed lines, clip paths, and `transform`. For `transform`, run the file through `npx svgo` first.

An icon with colors of its own keeps them with `KuiIcon(..., color = Color.Unspecified)`. Otherwise `KuiIcon` draws it in the content color.

## Network behavior

- Only `<base>/index.json` and `<base>/<name>.json` for the needed items are requested, and `<base>/icon/index.json` when a name is not in the index. No telemetry.
- `https://` is expected. Plain `http://` is accepted only for this machine (`localhost`, `127.0.0.0/8`, `[::1]`); any other host needs `--allow-http` on each command. URLs with credentials, a query, or a fragment are refused.
- Redirects are followed up to 5 times and only on the same origin, or from `http` to `https` on the same host.
- Each request, including its redirects and body, has 10 seconds in total.
- Limits: 4 MiB per response (decompressed), 1000 index items, 100 files per item, 512 KiB per file, and 200 items or 16 MiB per install.
- Responses are validated before use: required fields and types, `schemaVersion`, item name equal to the requested one, plain UTF-8 text, and no control characters in anything printed.

## npm package

`tooling/cli` is the npm package `kui-kt`; its command is `kui`. `tooling/cli/README.md` is the page npm shows, so keep repository details in this file. The tarball holds `dist/index.js`, `README.md`, `LICENSE` (a copy of the root one, checked by a test), and `package.json`.

```bash
bun run cli:build   # from repo root, or: bun --cwd tooling/cli build
```

The build runs `bun build ./src/index.ts --target=node --outfile=./dist/index.js`. `prepack` runs it too, so `npm pack` never ships a missing or stale bundle.

## Tests

```bash
bun test tooling/cli
```

`first-run.test.ts` covers detection, the question (in a pseudo-terminal, not on Windows), and the advice after an install.

Tests use temporary directories, fixture registries, and local servers on random ports. They need `node` and `npm` on `PATH` (the bundle, the network limits, and the tarball contents are checked with them) and are part of `bun run check`. `package-rewrite.test.ts` reads every `item.json` in `registry`, so new items are covered automatically.

Registry templates are kept in sync with `bun run registry:sync`; static artifacts are built with `bun run registry:build` (see `docs/registry.md`).
