# kui

Bun/TypeScript CLI for installing Kotlin UI source into a Compose project. Run it with Bun 1.4.3:

```bash
bun tooling/cli/src/index.ts help
bun tooling/cli/src/index.ts list
bun tooling/cli/src/index.ts init
bun tooling/cli/src/index.ts add button
bun tooling/cli/src/index.ts add card
bun tooling/cli/src/index.ts add button --dry-run
```

There is no npm package. Run the script from the target project's directory with the path to this repository's `tooling/cli/src/index.ts`, so `kui.json` and the copied files land in that project. `bun run cli` at the repository root is the same script and targets the current directory.

## Commands

- `kui init` writes `kui.json` in the current directory and never overwrites an existing file (it exits non-zero and says it left the file unchanged). It does not use the network.
- `kui add <item>` reads `kui.json`, resolves the item's `registryDependencies` recursively (deduplicated, cycle-checked, dependency first), and copies the files from `registry/` into the project. Parent directories are created automatically.
- `kui add <item> --dry-run` prints what would be written, skipped, or treated as a conflict without changing the disk.
- `kui list` prints the registry items.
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

All five fields must be non-empty strings when `kui add` reads the file.

## Target path mapping

`registry.json` file targets start with `ui/theme/` or `ui/components/`. The CLI replaces those prefixes with the configured directories and puts the result under `sourceDir`:

| Registry target | Destination |
| --- | --- |
| `ui/theme/<rest>` | `<sourceDir>/<themeDir>/<rest>` |
| `ui/components/<rest>` | `<sourceDir>/<componentsDir>/<rest>` |

With the default `kui.json`, `theme` installs to `composeApp/src/commonMain/kotlin/ui/theme/` and components such as `button`, `text`, `surface`, `icon-button` (directory `iconbutton`), `badge`, `card`, and `separator` install under `composeApp/src/commonMain/kotlin/ui/components/`.

## Conflict protection

The CLI never overwrites an existing destination file:

- Missing target: copied (parent directories created).
- Existing target with identical bytes: skipped.
- Existing target with different bytes: left untouched, listed as `conflict`, and the command exits non-zero. `--dry-run` reports the same conflict and also exits non-zero.

## Tests

```bash
bun test tooling/cli
```

Tests run against temporary directories and cover init, config protection, dependency order, custom directories, idempotency, conflicts, dry-run, missing config, and unknown items. They are part of `bun run check` via `bun run check:cli`.

Registry templates are kept in sync with `bun run registry:sync` (script at `tooling/sync-registry.ts`).
