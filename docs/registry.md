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
are unique, and file paths/targets cannot escape the registry/project. Any
failure prints an error and exits non-zero. Output is deterministic: items and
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
source file from `registry/`.

## Documentation site integration (for the integration stage)

1. In the docs build (outside `apps/docs` source if keeping the current
   boundary), generate the artifacts directly into the site's public directory:

   ```bash
   bun run registry:build --out apps/docs/public/r
   ```

   Cloudflare Workers static assets will then serve `/r/index.json` and
   `/r/<name>.json`. Make sure the build runs before `bun run docs:build` (for
   example in the deploy/site build pipeline), and that `apps/docs/public/r` is
   generated rather than hand-edited.

2. End-user commands, once a package name is chosen and published (the current
   `package.json` keeps `"private": true` and uses the candidate name
   `kotlin-ui-cli`):

   ```bash
   npx kotlin-ui-cli@latest init
   npx kotlin-ui-cli@latest add button
   npx kotlin-ui-cli@latest add card
   bunx kotlin-ui-cli@latest add card
   ```

   `npx`/`bunx` run the bundled Node-compatible single file (`dist/index.js`,
   requiring Node >= 20 or Bun). Packaged installs default to
   `https://kui.tszones.com/r`; `--registry`, `KUI_REGISTRY`, or
   `kui.json`'s `registry` field override it.

3. Headers for `/r/*`:

   - `Access-Control-Allow-Origin: *` (registry artifacts are public JSON; the
     CLI fetches them from any local project, and browser tooling may read
     them too). No credentials are sent, so a wildcard origin is sufficient.
   - `Content-Type: application/json; charset=utf-8` for `.json`.
   - Caching: `Cache-Control: public, max-age=300, stale-while-revalidate=86400`
     for `index.json` and item files, or content-hashed URLs if versioning is
     added later. Avoid `immutable` while URLs are unversioned so new items and
     fixes propagate; `max-age=300` keeps installs fresh within five minutes.
   - No authentication, no cookies, and no server-side writes.
