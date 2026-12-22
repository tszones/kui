# Registry build artifacts

`bun run registry:build` merges `registry/registry.json` with the
`item.json` of the theme and of every component and screen, and turns them and their files into a
static directory (default `dist/registry/`, gitignored) that can be hosted at
`https://kui.tszones.com/r/`.

```bash
bun run registry:build                    # writes dist/registry/
bun run registry:build --out <dir>        # custom output directory
bun run registry:build:check              # verify an existing build is current
bun run registry:build --require-history  # fail without the older versions, as the site does
```

The build validates that every referenced file exists, every
`registryDependencies` name is known, there are no dependency cycles, item names
are unique, and file paths/targets cannot escape the registry/project. The
result must also pass the CLI's own response validation (only `.kt` targets,
size limits, required metadata), so nothing is published that `kui add` would
refuse. Any failure prints an error and exits non-zero. `--out` is replaced on
every build; a non-empty directory that is not a previous build is refused. Output is deterministic: items and
files are sorted, two spaces of indentation, and no timestamps. `bun run check`
runs `registry:build` before the Kotlin and CLI checks.

## `index.json`

```json
{
  "schemaVersion": 1,
  "name": "kui",
  "version": "0.9.0",
  "style": "neutral",
  "description": "...",
  "compose": { "version": "...", "kotlin": "...", "...": "..." },
  "composeVersions": [
    {
      "version": "1.12.0",
      "kotlin": "2.2.10",
      "androidxVersion": "1.12.0",
      "androidxBom": "2026.08.00",
      "androidCompileSdk": "37",
      "androidGradlePlugin": "9.1.0"
    }
  ],
  "items": [
    {
      "name": "card",
      "title": "Card",
      "description": "...",
      "type": "registry:ui",
      "category": "layout",
      "dependencies": ["org.jetbrains.compose.runtime:runtime"],
      "registryDependencies": ["theme", "text", "surface"],
      "minCompose": "...",
      "minCompileSdk": "...",
      "files": [
        { "path": "components/card/files/KuiCard.kt", "target": "ui/components/card/KuiCard.kt", "type": "registry:file" }
      ]
    }
  ]
}
```

`index.json` contains item metadata and file paths/targets only, never file
contents. `items` is sorted by `name`; each item's `files` is sorted by `path`.

`composeVersions` is optional and lists the Compose versions the components were
tested with, oldest first. Each entry has the Compose Multiplatform version, the
Kotlin it was tested with, the `androidx.compose` artifacts with the same API, the
first Compose BOM that has them, and the `compileSdk` and Android Gradle Plugin
those artifacts require. `minCompose` of an item is the oldest entry it works with,
and `minCompileSdk` the `compileSdk` of that entry. `kui add` compares a project with
the items it installs and names the ones that need something newer.

- In `item.json`, `minCompose` is what [the matrix](../tooling/compat/README.md)
  found. Leave it out for a new item until the matrix has run: the build then uses the
  newest version. The build fails when an item says less than one it depends on.
- `minCompileSdk` and `compose` are not in `registry/`; the build adds them.
  `compose` is the entry that every item works with. The CLI before 0.4 knows only that one.
- When `compose` in `gradle/libs.versions.toml` changes, add an entry. A test compares the two.

`version` is the version of the CLI release the registry was published with.

`icons` is there when the registry has single icons: the name and version of the
icon set and how many there are. They are not in `items`, see below.

Optional item metadata such as `variants`, `sizes`, and `platforms` is preserved.

## `<name>.json`

One file per item (`theme.json`, `button.json`, `card.json`, ...), sorted and
encoded the same way as `index.json`. It repeats the item metadata and inlines
the exact UTF-8 file contents in `files[].content`:

```json
{
  "name": "card",
  "title": "Card",
  "description": "...",
  "type": "registry:ui",
  "category": "layout",
  "dependencies": ["..."],
  "registryDependencies": ["theme", "text", "surface"],
  "files": [
    {
      "path": "components/card/files/KuiCard.kt",
      "target": "ui/components/card/KuiCard.kt",
      "type": "registry:file",
      "content": "package dev.kui.components.card\n..."
    }
  ]
}
```

An item can also have `example`, up to 40 lines of Kotlin that use it inside
`KuiTheme`. `kui add` prints it after an install and adds the imports for every
`Kui...` name; other imports are lines in `example` that start with `import `.
Use only the item itself and what is in its `registryDependencies`, and names
that do not clash with other examples, because `kui add card input` prints both.
A test checks that every component has one.

The CLI reads `<registry>/index.json` for `list` and fetches
`<registry>/<name>.json` recursively for `add`. `content` is byte-for-byte the
source file from `registry/`, so it always says `dev.kui.*`. The CLI rewrites it
to the user's package at install time when `kui.json` has a `package` field; the
artifacts do not change.

## `themes.json`

What `--theme` puts together, copied from `registry/theme/themes.json`: `bases` (the grays), `accents`
(the colors), `corners`, and `sizes`. A base or an accent has up to four palettes, `light`, `dark`,
`highContrastLight`, and `highContrastDark`, each with only the roles that differ from
`KuiThemeDefaults.kt`. The build fails if a role or a name is not known. A registry without the file
works, but not with `--theme`.

After changing it, run `bun run registry:sync`. That writes every combination into
`core/ui/src/jvmTest/resources/themes.txt`, where `KuiThemesContrastTest` checks it. Look at the result
in a real page before you add one: the tests say that it can be read, not that it looks good.

## `history/`: every version of every file

`kui update` merges three texts: the file as it was installed, the file as it is in
the project, and the new one. The first is no longer in the registry, so the build
adds every content that a file has ever had:

- `history/<sha256>.kt` is one content, exactly as in `registry/`. The name is the
  SHA-256 of the content with LF line endings, so the file never changes and can be
  cached forever, and the CLI can check what it got.
- `history/index.json` lists the versions of each file, oldest first, with the time
  and title of the commit that brought them. The CLI reads it for projects without a
  record of what was installed, and to say what an update changes.

```json
{
  "schemaVersion": 1,
  "items": {
    "button": {
      "ui/components/button/KuiButton.kt": [
        { "sha256": "fd611c52...", "date": "2026-12-22T08:18:24Z", "change": "feat: Kui v0.1" }
      ]
    }
  }
}
```

The build reads them from the git history of `registry/` up to `HEAD`. The site is
always deployed from a commit of `main`, so everything that anybody could install is
in there. The alternatives were to keep copies in the repository, which is what git
already does, or to upload each version to a store, which a deploy could miss or
overwrite. What follows from it:

- The history of `main` must not be rewritten. A test looks for the files of
  `kui-kt` 0.1.0.
- The build needs a complete clone. A shallow one builds without `history/` and says
  so, or fails with `--require-history`. In CI, `git fetch --unshallow` runs first.
- Each changed file adds one static file to the site for good. Workers allows 20,000,
  and icons take 2,200.
- Icons have no history, because their files are made by the build. Unchanged ones can
  still be updated, edited ones cannot be merged.

The CLI before 0.5 never asks for `history/`.

## Icons

`icon/<name>.json` is one Lucide icon as an item: `kui add icon/search` fetches
`icon/search.json`. It has one Kotlin file and depends on the item `icon`, which
holds `KuiIcon` and `KuiIcons`. `icon/index.json` lists every icon with its tags,
and the old names that Lucide has replaced:

```json
{ "version": "1.95.0", "icons": { "search": ["find", "..."] }, "aliases": { "home": "house" } }
```

The CLI reads that list before it installs an icon, to follow old names and to
suggest names for a typo. Icons are kept out of `index.json` because `kui list`
prints it, and because the CLI refuses more than 1000 items there. `kui-kt` 0.1.0
and 0.2.0 do not know `icon/<name>`. They answer that there is no such item and
point to `kui list`, where the description of `icon` names the version it needs.
They also refuse the whole index when any item has a slash in `name` or
`registryDependencies`, so no `item.json` may depend on a single icon.

The Kotlin files are not in this repository. The build makes them from
`tooling/icons/lucide.json`; [tooling/icons](../tooling/icons/README.md) has the
details.

## Desktop components

An item with `"sourceSet": "desktop"` holds code that only compiles for the JVM,
such as `window`. The CLI writes its files to the same directories as others, but
in the source set for the desktop instead of `commonMain`. Items that it depends on
stay where they are.

The build writes such an item to `desktop/<name>.json`. The CLI before 0.6 would not
know the field and copy the files into `commonMain`, where they break the build for
Android and iOS. So `<name>.json` is an item without files whose dependency is not a
valid name but a sentence: those versions refuse it before they write anything, and
their error message has the command for the newest version in it.

## Screens

An item with `"type": "registry:screen"` is a whole page, such as `login-01`, in `registry/screens/<name>`. Its files
have targets below `ui/screens/<name without hyphens>/` and the package `dev.kui.screens.<name without hyphens>`. A
number in the name leaves room for another layout of the same page.

The CLI before 0.7 refuses an index with a target it does not know, and with it every command in a project that has
nothing to do with screens. So the parts it reads look as before, and the new ones are next to them:

| File | What is in it |
| --- | --- |
| `index.json`, `items` | The screen without files, so that `kui list` shows it |
| `index.json`, `screens` | The same with its files, like any other item |
| `screen/<name>.json` | The item with the contents of its files |
| `<name>.json` | An item that older versions refuse with the command for the newest one, as for `window` |
| `history/screens.json` | What `history/index.json` is for the components |

A screen may depend on single icons, because no version that refuses them reads it.

## Hosting on the documentation site

`apps/docs` serves the artifacts at `/r/index.json`, `/r/<name>.json`, `/r/icon/<name>.json`, `/r/desktop/<name>.json`, and `/r/screen/<name>.json`. Its
`dev` and `build` scripts first run
`bun ../../tooling/build-registry.ts --out public/r`, so there is no separate
step. `apps/docs/public/r/` is generated and gitignored.

- Headers for `/r/*` are in `apps/docs/public/_headers`: JSON with CORS open to
  any origin and `public, max-age=300, stale-while-revalidate=86400`. Only
  `/r/history/*.kt` is `immutable`, because those names change with the content.
- There is one file for each icon, more than 2,000. Workers allows 20,000 static
  files.
- Unknown paths under `/r/` get a JSON 404 from `apps/docs/src/server.ts`. A 200
  HTML page would make the CLI report "Invalid JSON" instead of "not found".
- Do not redirect `/r/*` to another host. The CLI only follows same-origin
  redirects.

After deploying, check `/r/index.json`, `/r/button.json`, and an unknown `/r/`
path on the live domain, and that a file from `/r/history/index.json` is served.

To check a local build, run `bun run docs:preview` and, in an empty directory:

```bash
bun <repo>/tooling/cli/src/index.ts add card input --source-dir src --package com.example.app --registry http://127.0.0.1:4317/r
```

This writes 14 files with no `dev.kui` left in them.

## How the site shows `kui`

Commands on the site come from one place, `apps/docs/src/lib/cli.ts`. With
`CLI_PUBLISHED` set to `true` they read `npx <package>@latest ...`; with `false`
they assume an alias to a checkout. The package name is read from
`tooling/cli/package.json`.

## Imports in documentation examples

Examples use `com.example.app.ui...`, the same placeholder as the `--package`
option. The last package segment is the directory name, not the item name:
`icon-button` is imported from `...components.iconbutton`. Without `package` in
`kui.json`, imports start with `dev.kui.components` and `dev.kui.theme`.
