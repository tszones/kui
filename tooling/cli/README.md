# kui

TypeScript CLI for installing Kotlin UI source into a Compose Multiplatform project. It runs as a Bun script from this repository or as a single Node >= 20 / Bun-compatible bundled file (`dist/index.js`, shebang `#!/usr/bin/env node`).

## Running from the repository

```bash
bun tooling/cli/src/index.ts help
bun tooling/cli/src/index.ts init
bun tooling/cli/src/index.ts list
bun tooling/cli/src/index.ts add button
bun tooling/cli/src/index.ts add card --dry-run
bun tooling/cli/src/index.ts add card --registry http://127.0.0.1:8080
```

When run from `tooling/cli/src/index.ts`, the default registry is this repository's `registry/` directory (development mode, no network). The bundled `dist/index.js` defaults to `https://kui.tszones.com/r`. Both print the registry actually used.

## Registry source priority

1. `--registry <url-or-local-dir>`
2. `KUI_REGISTRY` environment variable
3. `registry` field in `kui.json` (optional; relative paths resolve against the project directory)
4. Default: repository `registry/` from source, `https://kui.tszones.com/r` from the bundled package

Remote registries are static directories built by `bun run registry:build` and served at `<base>/index.json` plus `<base>/<name>.json`. Local directories can be either a built artifact directory or this repository's source `registry/` directory. Every `add`/`list`/`init` prints `Registry: <resolved source>`. No telemetry and no network requests other than the registry fetches.

## Commands

- `kui init [--registry <url-or-dir>]` writes `kui.json` in the current directory and never overwrites an existing file (it exits non-zero and says it left the file unchanged). It does not use the network. `--registry` is written into the optional `registry` field; otherwise that field is omitted.
- `kui add <item...> [--registry <url-or-dir>] [--dry-run]` reads `kui.json`, fetches each item, recursively resolves `registryDependencies` (deduplicated, cycle-checked, dependency first), and copies files into the project. Multiple items can be installed in one invocation; shared dependencies are copied once. Parent directories are created automatically. After the summary it prints the deduplicated Gradle dependencies needed by the installed items.
- `kui add <item...> --dry-run` prints what would be written, skipped, or treated as a conflict without changing disk.
- `kui list [--registry <url-or-dir>]` prints the items in the registry index.
- `kui help` prints usage.

## kui.json

`kui init` writes:

```json
{
  "style": "neutral",
  "platform": "multiplatform",
  "sourceDir": "composeApp/src/commonMain/kotlin",
  "componentsDir": "ui/components",
  "themeDir": "ui/theme"
}
```

All five fields must be non-empty strings when `kui add` reads the file. `registry` is optional; if present it must be a string.

## Target path mapping and safety

`registry.json` file targets start with `ui/theme/` or `ui/components/`. The CLI replaces those prefixes with the configured directories and puts the result under `sourceDir`:

| Registry target | Destination |
| --- | --- |
| `ui/theme/<rest>` | `<sourceDir>/<themeDir>/<rest>` |
| `ui/components/<rest>` | `<sourceDir>/<componentsDir>/<rest>` |

With the default `kui.json`, `theme` installs to `composeApp/src/commonMain/kotlin/ui/theme/` and components such as `button`, `text`, `surface`, `icon-button` (directory `iconbutton`), `badge`, `card`, and `separator` install under `composeApp/src/commonMain/kotlin/ui/components/`.

The CLI refuses targets containing `..` or absolute paths, and verifies every destination stays inside the project directory and the configured theme/components directory. Files are only written under the directories configured in `kui.json`.

## Conflict protection

The CLI never overwrites an existing destination file:

- Missing target: copied (parent directories created).
- Existing target with identical bytes: skipped.
- Existing target with different bytes: left untouched, listed as `conflict`, and the command exits non-zero. `--dry-run` reports the same conflict and also exits non-zero.

## Network errors

HTTP requests time out after 10 seconds. Connection failures / offline hosts, 404 unknown items or indexes, and invalid JSON all print a specific error and exit non-zero.

## npm package readiness (not published)

`tooling/cli/package.json` uses the candidate name `kotlin-ui-cli` with `"private": true`, `bin: { "kui": "./dist/index.js" }`, an `engines.node >= 20` hint, and a `files` allowlist (`dist`, `README.md`). Build the single file:

```bash
bun run cli:build   # from repo root, or: bun --cwd tooling/cli build
```

The build runs `bun build ./src/index.ts --target=node --outfile=./dist/index.js`. Candidate name checks via read-only `npm view`: `kui` and `kui-cli` are already taken; `kotlin-ui`, `kotlin-ui-cli`, `@kotlin-ui/cli`, and `@kotlinui/cli` returned 404 (unclaimed at check time). Do not publish until the owner chooses a name and removes `"private": true`.

## Tests

```bash
bun test tooling/cli
```

Tests use temporary directories and a fixture registry, and cover init/config protection, dependency order, custom directories, idempotency, conflicts, dry-run, missing config/unknown items, registry build output (including byte-identical content and failure cases), remote add (single/multiple/dependencies/conflicts/dry-run), 404/offline/invalid JSON, path-escape rejection, registry source priority, and a bundled Node artifact smoke test. They are part of `bun run check` via `bun run check:cli`.

Registry templates are kept in sync with `bun run registry:sync`; static artifacts are built with `bun run registry:build` (see `docs/registry.md`).
