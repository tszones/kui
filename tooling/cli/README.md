# kui

Bun/TypeScript CLI skeleton. Run it with Bun from the repository root:

```bash
bun tooling/cli/src/index.ts help
bun tooling/cli/src/index.ts list
bun tooling/cli/src/index.ts init
bun tooling/cli/src/index.ts add button
```

`list` and `add` read `registry/registry.json`. `init` and `add` only print the plan. They do not copy Kotlin sources or edit a project. There is no npm package.

This replaces the earlier idea of a Kotlin/JVM CLI. Compose code stays on Gradle in `core/ui`. Registry templates are kept in sync with `bun run registry:sync` (script at `tooling/sync-registry.ts`).
