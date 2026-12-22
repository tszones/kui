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
  "name": "kotlin-ui",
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

## Documentation site integration (for the integration stage)

### 1. Generate `/r/`

Run from the repository root, before every docs build:

```bash
bun run registry:build --out apps/docs/public/r
bun run docs:build
```

`/r/index.json` and `/r/<name>.json` are then served as static assets.

- Use exactly `public/r`, not `public`: the output directory is replaced.
- Treat it as generated. Add `apps/docs/public/r/` to `.gitignore`.
- A missing item must return a real 404. If the site answers unknown paths with
  a 200 HTML page, the CLI reports "Invalid JSON" instead of "not found".
  On 2026-12-21 the live site, which has no `/r/` yet, answered
  `/r/index.json` with a 500; check unknown `/r/` paths after deploying.
- Do not redirect `/r/*` to another host. The CLI only follows same-origin
  redirects.

### 2. Headers for `/r/*`

```text
/r/*
  Access-Control-Allow-Origin: *
  Content-Type: application/json; charset=utf-8
  Cache-Control: public, max-age=300, stale-while-revalidate=86400
```

The JSON is public and needs no cookies or authentication. Do not use
`immutable` while the URLs are unversioned.

### 3. Check it

With the built site running locally on `<port>`, in an empty directory:

```bash
bun <repo>/tooling/cli/src/index.ts init --package com.example.app
bun <repo>/tooling/cli/src/index.ts add card --registry http://127.0.0.1:<port>/r
```

This should write 10 files (theme, text, surface, card) with no `dev.kui` left
in them.

### 4. What the installation page should say

The package is not published. Until the owner picks a name and publishes it,
do not present `npx` commands as working; show the repository form
(`bun <repo>/tooling/cli/src/index.ts ...`). After publishing, with the final
name in place of `kotlin-ui-cli`:

```bash
npx kotlin-ui-cli@latest init --package com.example.app
npx kotlin-ui-cli@latest add card
```

`bunx kotlin-ui-cli@latest ...` is equivalent. Node >= 20 or Bun is required.
The published CLI uses `https://kui.tszones.com/r` by default.

Make `--package` part of the main path, and tell readers to replace
`com.example.app` with their own package.

### 5. Imports in documentation examples

`package` decides what users import:

| `kui.json` | Import for `KuiCard` |
| --- | --- |
| `"package": "com.example.app"` | `com.example.app.ui.components.card.KuiCard` |
| no `package` | `dev.kui.components.card.KuiCard` |

- Write examples with `com.example.app`, the same placeholder as the `init`
  command:

  ```kotlin
  import com.example.app.ui.components.card.KuiCard
  import com.example.app.ui.theme.KuiTheme
  ```

- State once, on the installation page: "Examples use `com.example.app`.
  Replace it with the `package` in your `kui.json`. If you did not set one,
  imports start with `dev.kui.components` and `dev.kui.theme`."
- The last package segment is the directory name, not the item name:
  `icon-button` is imported from `...components.iconbutton`.
- `ui.components` and `ui.theme` follow `componentsDir` and `themeDir`, so they
  differ for users who changed those.
- Mention that setting `package` after installing makes existing files show up
  as conflicts, so it is best set at `init`.
