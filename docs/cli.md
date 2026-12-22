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

- `kui add <item...> [--source-dir <dir>] [--package <name>] [--theme <name>] [--registry <url-or-dir>] [--allow-http] [--dry-run]` fetches each item, recursively resolves `registryDependencies` (deduplicated, cycle-checked, dependency first), and copies files into the project. Without `kui.json` it first works out the same values as `init` and writes them along with the files. With `kui.json`, `--source-dir` and `--package` must agree with it.
- `kui add icon/<name>` adds a single Lucide icon as one Kotlin file, together with `KuiIcon`. An old Lucide name installs the icon that replaced it. A name that does not exist is an error with the closest ones, found by name and by tag.
- `kui add ./logo.svg` converts an SVG file of the project the same way. The icon is named after the file. See [Your own SVG files](#your-own-svg-files).
- `kui add <item...> --dry-run` prints what would be written, skipped, or treated as a conflict, including the package mapping, without changing disk.
- `kui add theme --theme <name>` installs the theme with other colors, corners, or sizes. See [Themes](#themes).
- `kui diff [item...] [--registry <url-or-dir>] [--allow-http] [--json]` compares every installed file with what was installed and with what the registry has now. It never writes. With names it prints the changes of the user and those of the update as two unified diffs per file.
- `kui update [item...] [--theme <name>] [--registry <url-or-dir>] [--allow-http] [--dry-run] [--yes]` installs the newest version of the named items, or of all but the screens, with their dependencies. See [Updates](#updates).
- `kui init [--source-dir <dir>] [--package <name>] [--theme <name>] [--registry <url-or-dir>] [--allow-http]` writes `kui.json` in the current directory and never overwrites an existing file or link. It uses the network only to check the name in `--theme`. `--registry` and `--theme` are saved in the file.
- `kui list [--registry <url-or-dir>] [--allow-http]` prints the items in the registry index, and one line for all icons.
- `kui help`, `--help`, `-h` (also after a command) print usage.

Options go after the command. Unknown commands, options, and extra arguments are errors.

Exit codes: `0` on success, `1` on any error or conflict (including `--dry-run` with conflicts). `diff` exits with `0` whatever it finds.

## Finding the module and package

`gradle.ts` reads the build as text and `detect.ts` picks from it. Nothing is executed, no Gradle file is changed, and nothing is sent anywhere.

- **Build**: the nearest directory with `settings.gradle(.kts)`, going up from the current one. Literal `include` calls and `projectDir` assignments are read. If modules are computed, directories with a build script are searched as well.
- **Kind**: multiplatform with `src/commonMain`, Android with an Android plugin or `src/main/AndroidManifest.xml`, JVM with the Kotlin JVM plugin or `src/main/kotlin`. A multiplatform module with only other source sets, such as a web entry point, is not a candidate.
- **Compose**: the Compose plugins, `buildFeatures { compose = true }`, or an `androidx.compose` import, which covers convention plugins.
- **Choice**: modules with Compose before those without, then multiplatform before the rest. Only modules below the current directory count. One left: used. Several: a numbered question in a terminal, otherwise exit code `1` and one command per module. A question is asked only when stdin and stdout are terminals and `CI` is not set.
- **Source directory**: `src/commonMain/kotlin`, or whichever of `src/main/kotlin` and `src/main/java` has Kotlin files. The package directories are appended unless the existing sources leave them out.
- **Desktop source directory**: for items with `sourceSet: "desktop"`, `sourceDir` with `commonMain` replaced by the source set of the `jvm()` target, which `desktop.ts` reads from the build script. `sourceDir` itself in a JVM module. In an Android module, or a multiplatform one without a `jvm()` target, `add` writes nothing and exits with `1`.
- **Package**: the Android `namespace` when the sources use it, otherwise what their packages have in common, otherwise `namespace`, `applicationId`, `mainClass`, or `group`. If none is there, it is asked for like the module.

`add` without a Gradle project writes nothing unless `--source-dir` and `--package` are given. `init` without one falls back to `composeApp/src/commonMain/kotlin` and says so. When `sourceDir` is not in any module of the build, `add` installs and warns.

Commands in messages start with what the user typed: `npx kui-kt@latest`, `bunx kui-kt@latest`, `npx kui` for a dev dependency, or `kui` (`runner.ts`). For `pnpm dlx` and `yarn dlx` they name the version that is running. By default both pass over versions that are less than a day old (pnpm since 11, Yarn since 4.15), so `@latest` can be an older version there. The installation page and `tooling/cli/README.md` name the version for pnpm as well: the site takes it from `package.json`, and the build of the CLI writes it into the README.

## After an install

`guide.ts` compares the module with what the installed items need, from `minCompose` and `composeVersions` in the registry index, and prints only what is missing:

- Compose, the Compose BOM, or Kotlin when an item needs a newer one, with the names of those items. `compileSdk` and the Android Gradle Plugin when they are too old for the Compose the project has or has to move to. The Compose compiler plugin when the module does not have it. Values that are not written down literally, or in the version catalog or `gradle.properties`, are not checked.
- A block for the end of the build script when Compose Foundation is not declared. It is the only module components need, because it exposes Runtime, UI, and Animation. The version is the project's own if it is new enough, and is left out next to a BOM. A project without Compose gets the newest version that its Kotlin, `compileSdk`, and Android Gradle Plugin allow. Android modules get the `androidx.compose` coordinates. With a Compose older than 1.13.0, desktop modules, and the desktop source set for a component like `window`, get `compose.desktop.currentOs` without the Material that it depends on. Since 1.13.0, Foundation is enough there too, and the Compose plugin calls `currentOs` deprecated.
- Code that uses the requested items, from their `example` in the registry, with imports for this project. With more than three items, only the first one has its code printed.

## kui.json

In a new multiplatform project, `kui init` writes:

```json
{
  "style": "neutral",
  "package": "com.example.app",
  "sourceDir": "shared/src/commonMain/kotlin/com/example/app",
  "componentsDir": "ui/components",
  "themeDir": "ui/theme",
  "screensDir": "ui/screens"
}
```

`package`, `theme`, `registry`, and `screensDir` are optional strings; the other four fields must be non-empty strings. Files written before 0.5 also have `platform`, which nothing used. It is ignored, but the CLI before 0.5 refuses a file without it. Files written before 0.7 have no `screensDir`, which then is `ui/screens`. The four directories are project-relative and use `/`. Absolute paths, `..`, empty segments, backslashes, and `:` are refused.

## Package rewriting

With `package` set, `add` rewrites every reference in the copied source: package declarations, imports, qualified names, KDoc links, and strings.

| In the registry | In your project | With the config above |
| --- | --- | --- |
| `dev.kui.components.<x>` | `<package>.<componentsDir with dots>.<x>` | `com.example.app.ui.components.<x>` |
| `dev.kui.theme` | `<package>.<themeDir with dots>` | `com.example.app.ui.theme` |
| `dev.kui.screens.<x>` | `<package>.<screensDir with dots>.<x>` | `com.example.app.ui.screens.<x>` |

- File locations do not depend on `package`: `KuiCard.kt` goes to `<sourceDir>/ui/components/card/`. Package directories are part of `sourceDir`, as in the example. Leaving them out also works; Kotlin allows omitting the common root package from the directory tree.
- Every segment of `package`, `componentsDir`, `themeDir`, and `screensDir` must be a plain Kotlin identifier. Hyphens, leading digits, and hard keywords such as `in` or `object` are refused.
- A `dev.kui` reference outside `components`, `theme`, and `screens` has no destination, so the install stops before writing anything.
- Without `package`, files are copied unchanged and keep `dev.kui.*`.
- Skip and conflict detection compare rewritten content. Adding or changing `package` after installing therefore reports the old files as conflicts. Delete the ones you have not edited and run `add` again, or change the package in them.

## Target path mapping and safety

| Registry target | Destination |
| --- | --- |
| `ui/theme/<rest>` | `<sourceDir>/<themeDir>/<rest>` |
| `ui/components/<rest>` | `<sourceDir>/<componentsDir>/<rest>` |
| `ui/screens/<rest>` | `<sourceDir>/<screensDir>/<rest>` |

Registry content is treated as untrusted when deciding where to write:

- A target must be below one of those roots, use `/`, consist of portable ASCII segments (no `..`, empty segments, drive letters, backslashes, or hidden names), and end in `.kt`. No other file type is installed.
- Existing symbolic links are followed only while they stay inside the project. A link that leaves the project, or a broken link, stops the install.
- Two items that install the same path are refused.

This limits where and what kind of file is written. It does not vouch for the Kotlin code itself: only use registries you trust, and review the copied source like any other change.

## Writes and conflicts

All targets are checked before the first write. New files are staged as `.kui-<uuid>.tmp` next to their target and then renamed. If any step fails, everything written by that run, including a new `kui.json`, is removed and the error says so; anything that could not be removed is listed. A killed process cannot clean up: `.kui-*.tmp` files may remain and can be deleted, and running `add` again completes the install.

`add` never overwrites an existing file:

- Missing target: written.
- Same content: skipped, and only counted in the output. CRLF and LF line endings count as the same, because Git for Windows checks files out with CRLF by default.
- Edited by the user, in an item that only comes along with the requested ones, and the registry has no newer version (`.kui/` says which one it was made from): left untouched, listed as `keep`.
- As it was installed, with a newer version in the registry: left untouched and listed as `older`. The command exits `1` and names the `update` to run, because the new files may need the newer version.
- Any other different content: left untouched, listed as `conflict`, and the command exits `1`. Other missing files are still written.

## Themes

`--theme` changes one file, `KuiThemeDefaults.kt`. `theme.ts` reads the name, takes its parts from `themes.json` in the registry, and writes the values into the Kotlin of the registry before anything else sees it. Comments and the order of the declarations stay, so a later version merges as usual. The site uses the same module, so both give the same file.

- A name is `<grays>-<color>-<corners>-<sizes>` with parts left out, in any order. The usual form is saved as `theme` in `kui.json`, and a name that means the default is saved as `neutral`. A color can be six hex digits.
- `css.` and 140 characters are colors and corners without a name: 17 colors for light, 17 for dark, and 3 sizes as Base64, with `_` and `.` for `+` and `/`. The themes page of the site makes them from CSS variables (`theme-css.ts`). The order of the colors is part of the format and must not change. `readableColors` makes the high contrast palettes from the other two.
- `add --theme` replaces the file if it is as it was installed, and otherwise stops before it writes anything. `update --theme` merges, like any update.
- A theme that was chosen is not in the history of the registry. Its text as installed is kept in `.kui/theme.txt`, and the next update merges from there. Without that file, an unchanged theme is still recognized by its checksum, and a changed one is left as it is.
- For a color given in hex, `add` and `update` print the pairs that have too little contrast, and the nearest color that has enough.

## Updates

Three texts decide what happens to a file: what was installed, what is in the project, and what the registry has now. `state.ts` finds them and gives each file a status, `merge.ts` merges, and `update.ts` holds the two commands.

**The record** is `.kui/<item>.json`, written by `add` and `update` (`record.ts`):

```json
{
  "version": "0.7.0",
  "files": {
    "ui/components/button/KuiButton.kt": "b356060ae700..."
  }
}
```

- The keys are registry targets, so the record stays right when `sourceDir` or one of the other directories changes. `version` is that of the registry, for people who read the file.
- The value is the SHA-256 of the file in the registry, with LF line endings and before the package was rewritten. It is also the name under which the registry keeps that version (`docs/registry.md`), so nothing else has to be stored. To see whether a file was edited, the package is changed back and the hash compared.
- An unedited file whose version this registry never had came from another registry, and is left alone.
- There is one file per item, so branches that add different items never touch the same one. A single lock file would conflict whenever two items are neighbors in it.
- A copy of the installed files in the project was the alternative to the registry. It would work offline, but double the source in every repository, show up in searches, and still not help projects that have no record.

**Without a record**, which is any project from before 0.5, or one that is damaged, the file is compared with all its versions in `history/`. An exact match is found by its hash. Otherwise the version with the most lines in common is the base, and of two that are equally close the older one, because a base that is too old can only ask too much. Below half of the lines in common, nothing is assumed and the file is left alone. Items are found by the files they would install. Single icons are not, because an icon the user drew looks the same.

**The merge** works on lines, like `git merge-file`. Changes in the same or neighboring lines are a conflict, and both versions stay in the file between `<<<<<<<`, `=======`, and `>>>>>>>`. Until those are gone, `update` refuses to touch the item. Line endings and a byte order mark stay as they are in the project. A file that is not UTF-8 is left alone.

**Screens** are only updated by name. They are pages of the app that somebody has filled with their own texts and fields, so nearly every update would be a merge, often with conflicts, and one that nobody asked for would get in the way of updating the components. Without names, `update` lists the screens that have a new version. With the name, a screen is merged like any other item, and `diff` treats all items the same. Components that a screen depends on are updated with the rest.

**What `update` never does**: write over an edit without a merge, delete a file, bring back a file that was in the record and is gone, or write a file that exists somewhere else in the project under the same name.

**Interruptions.** Files are written like those of `add`: all are staged, checked once more against what was read, and renamed. A failure restores the old contents. Before the first rename, `.kui/unfinished_update.json` lists what is about to happen. If the process is killed, every file is either old or new, and the next command reads that list to know which. `update` removes it and the staged files, and running it again finishes the update.

**Git** is only asked which of the files have changes that are not committed. In a terminal, `update` names them before it asks. Without one, as in a script or an agent, it does not ask and writes, with one exception: if it would merge into a file that is not committed, it writes nothing and exits with `1`, because nobody could get the earlier text back. `--yes` merges anyway. Without a git repository it writes.

## Your own SVG files

`svg.ts` reads the file and writes a Kotlin file with the same shapes and numbers. It is also what makes the Lucide icons, so both look alike. It understands paths, circles, ellipses, rectangles, lines, polygons, groups, solid colors, opacity, and `style` attributes. Everything it would draw wrong is an error, and nothing is written: gradients, patterns, masks, filters, text, `<style>`, `<use>`, dashed lines, clip paths, and `transform`. For `transform`, run the file through `npx svgo` first.

An icon with colors of its own keeps them with `KuiIcon(..., color = Color.Unspecified)`. Otherwise `KuiIcon` draws it in the content color.

## Network behavior

- Only `<base>/index.json` and `<base>/<name>.json` for the needed items are requested, and `<base>/icon/index.json` when a name is not in the index. `diff` and `update` also request `<base>/history/index.json` and the versions they need from `<base>/history/`. No telemetry.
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

The build writes the version into `README.md` (`fill-readme.ts`) and runs `bun build ./src/index.ts --target=node --outfile=./dist/index.js`. After raising the version, run it and commit the README; a test compares them. `prepack` runs it too, so `npm pack` never ships a missing or stale bundle.

## Tests

```bash
bun test tooling/cli
```

`update.test.ts` covers `diff` and `update`. It kills the process, and makes the disk fail, at each write. `merge.test.ts` checks what holds for any three files on thousands of random ones. `first-run.test.ts` covers detection, the question (in a pseudo-terminal, not on Windows), and the advice after an install.

Tests use temporary directories, fixture registries, and local servers on random ports. They need `node` and `npm` on `PATH` (the bundle, the network limits, and the tarball contents are checked with them) and are part of `bun run check`. `package-rewrite.test.ts` reads every `item.json` in `registry`, so new items are covered automatically.

Registry templates are kept in sync with `bun run registry:sync`; static artifacts are built with `bun run registry:build` (see `docs/registry.md`).
