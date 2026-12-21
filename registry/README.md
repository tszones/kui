# Registry

This directory is the source distribution index. It is not a Gradle module and not a published package.

`registry.json` is the index the CLI reads. Paths inside it are relative to this directory. `target` is where a future `kui add` would place the file inside a user's Compose source set, under `ui/`.

Two dependency fields:

- `dependencies`: Gradle modules the copied source needs (Compose Runtime, Foundation, UI). Versions stay in the user's catalog.
- `registryDependencies`: other registry items that must be installed first. `button` depends on `theme`.

`core/ui` is the in-repo place to develop the same sources. Copying into an app should come from here, not from a dependency on `:core:ui`. Nothing syncs the two trees yet; v0.1 keeps them as matching scaffolds.

The CLI does not copy files. See `tooling/cli`.
