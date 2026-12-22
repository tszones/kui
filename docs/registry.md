# Registry build artifacts

`bun run registry:build` turns `registry/registry.json` plus its files into a
static directory (default `dist/registry/`, gitignored) that can be hosted at
`https://kui.tszones.com/r/`.

```bash
bun run registry:build                    # writes dist/registry/
bun run registry:build --out <dir>        # custom output directory
bun run registry:build:check              # verify an existing build is current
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
  "version": "0.1.0",
  "style": "neutral",
  "description": "...",
  "items": [
    {
      "name": "card",
      "title": "Card",
      "description": "...",
      "type": "registry:ui",
      "category": "layout",
      "dependencies": ["org.jetbrains.compose.runtime:runtime"],
      "registryDependencies": ["theme", "text", "surface"],
      "files": [
        { "path": "components/card/files/KuiCard.kt", "target": "ui/components/card/KuiCard.kt", "type": "registry:file" }
      ]
    }
  ]
}
```

`index.json` contains item metadata and file paths/targets only, never file
contents. `items` is sorted by `name`; each item's `files` is sorted by `path`.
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

The CLI reads `<registry>/index.json` for `list` and fetches
`<registry>/<name>.json` recursively for `add`. `content` is byte-for-byte the
source file from `registry/`, so it always says `dev.kui.*`. The CLI rewrites it
to the user's package at install time when `kui.json` has a `package` field; the
artifacts do not change.

## Hosting on the documentation site

`apps/docs` serves the artifacts at `/r/index.json` and `/r/<name>.json`. Its
`dev` and `build` scripts first run
`bun ../../tooling/build-registry.ts --out public/r`, so there is no separate
step. `apps/docs/public/r/` is generated and gitignored.

- Headers for `/r/*` are in `apps/docs/public/_headers`: JSON with CORS open to
  any origin and `public, max-age=300, stale-while-revalidate=86400`. Do not use
  `immutable` while the URLs are unversioned.
- Unknown paths under `/r/` get a JSON 404 from `apps/docs/src/server.ts`. A 200
  HTML page would make the CLI report "Invalid JSON" instead of "not found".
- Do not redirect `/r/*` to another host. The CLI only follows same-origin
  redirects.

After deploying, check `/r/index.json`, `/r/button.json`, and an unknown `/r/`
path on the live domain.

To check a local build, run `bun run docs:preview` and, in an empty directory:

```bash
bun <repo>/tooling/cli/src/index.ts init --package com.example.app
bun <repo>/tooling/cli/src/index.ts add card input --registry http://127.0.0.1:4317/r
```

This writes 13 files with no `dev.kui` left in them.

## How the site shows `kui`

Commands on the site come from one place, `apps/docs/src/lib/cli.ts`. With
`CLI_PUBLISHED` set to `true` they read `npx <package>@latest ...`; with `false`
they assume an alias to a checkout. The package name is read from
`tooling/cli/package.json`.

## Imports in documentation examples

Examples use `com.example.app.ui...`, the same placeholder as the `init`
command. The last package segment is the directory name, not the item name:
`icon-button` is imported from `...components.iconbutton`. Without `package` in
`kui.json`, imports start with `dev.kui.components` and `dev.kui.theme`.
