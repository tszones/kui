---
name: kui
description: >-
  Copy-in UI components and whole screens for Kotlin mobile apps on Jetpack Compose and Compose
  Multiplatform, Android first with iOS through Kotlin Multiplatform. Use when a Kotlin, Android, or
  Compose Multiplatform project needs UI components, pages, or icons; when the project already uses
  Kui (kui.json, KuiTheme, KuiButton); or when the user asks for shadcn/ui-style components in Kotlin:
  shadcn for Kotlin, shadcn for Jetpack Compose, shadcn for Compose Multiplatform, or Kotlin shadcn.
  Covers finding items, installing them as source the project owns, theming, and compiling.
license: MIT
---

# Kui for Kotlin, Jetpack Compose, and Compose Multiplatform

Kui is an independent, MIT-licensed project that brings the shadcn/ui copy-in model to Kotlin. It is not a port of shadcn/ui and is not affiliated with it. Every item is Kotlin source copied into the project, not a library dependency, and nothing uses Material.

Kui is built for mobile first: Android, and Kotlin Multiplatform projects that share UI with iOS. Desktop and web are supported as extras.

## When to use this skill

- A Kotlin, Android, or Compose Multiplatform project needs components, a whole page, or icons, and the project does not have them yet.
- The user mentions `kui.json`, `KuiTheme`, `KuiButton`, `npx kui-kt`, or asks for shadcn/ui-style components in Kotlin or Jetpack Compose.
- The user asks whether Kotlin has a shadcn/ui and wants the copy-in workflow.

Do not use Kui for a React Native or web app: it is Kotlin and Compose only.

## Workflow

### 1. Check what the project already has

Work from the Gradle project root, the directory with `settings.gradle.kts`.

- Read `kui.json` if it exists. It stores `package`, `sourceDir`, `componentsDir`, `themeDir`, and usually `screensDir`.
- Look for existing Kui files in `sourceDir` (`KuiButton.kt`, `KuiTheme.kt`, and so on) and read the ones you plan to use. Installed files are the user's: they may differ from the registry.
- Never overwrite or duplicate a component the user has changed. `kui add` never overwrites, but it exits with code 1 when it finds a conflict.

### 2. Find the item

Use the hosted MCP server when it is available at `https://kui.tszones.com/mcp`. It is Streamable HTTP and needs no account or API key:

- `search_items` with `query` and optional `type` (`component`, `screen`, or `icon`) returns registry names and exact install commands.
- `get_item` with a `name` returns the docs URL, dependencies, files, and example Kotlin. Call it before adding an item you have not used.
- `list_components` lists components by category, `search_icons` finds a Lucide icon, and `read_doc` reads a docs page such as `/docs/installation`, `/docs/cli`, `/docs/theming`, `/docs/screens`, or `/docs/assistants`.

Without MCP, read `https://kui.tszones.com/llms.txt` for an index of every page, or append `.md` to any docs URL, for example `https://kui.tszones.com/docs/components/button.md`.

For a whole page, start from a screen before building one out of components.

### 3. Install

Run from the Gradle project root, never from inside a module folder:

```bash
npx kui-kt@latest add button
```

- Needs Node 20 or later. `bunx kui-kt@latest add button` works too.
- Add several items at once: `npx kui-kt@latest add card input icon/search`.
- Preview without writing: append `--dry-run`.
- Icons are `icon/<name>`, for example `icon/chevron-down`.
- A screen such as `login-01` copies the whole page plus the components and icons it uses.

The first run writes `kui.json`. Do not change `package` there after files are installed: the installed files keep the old package and new ones would collide with them.

If the CLI cannot pick a module (several match, or there is no terminal), it exits with code 1 and prints one command per module. Run that command with its `--source-dir` and `--package`, or ask the user which module to use.

### 4. Wire it into the app

- Take the imports from the command output; they match `kui.json`. Examples: `com.example.app.ui.components.button.KuiButton`, `com.example.app.ui.components.button.KuiButtonText`, and `com.example.app.ui.theme.KuiTheme`.
- Wrap the app once in `KuiTheme { ... }` and paint the background once with `LocalKuiColors.current.background`, as in `Modifier.fillMaxSize().background(LocalKuiColors.current.background)`. Do not add a `MaterialTheme`; if the app already has one, follow `https://kui.tszones.com/docs/material`.
- Use theme tokens instead of hard-coded values: `LocalKuiColors`, `LocalKuiTypography`, `LocalKuiRadius`, `LocalKuiSpacing`, `LocalKuiControlSizes`, and `LocalKuiMotion`. Components already read them.
- Reuse installed components and their parts (`KuiButton` with `KuiButtonText`, `KuiCard` with `KuiCardHeader`, `KuiCardTitle`, and so on). Do not hand-write a replacement control.
- Design for a phone first: one column, touch-sized controls. `window` is desktop only and installs only on a JVM desktop target; do not call it from mobile code.
- Do not add Material or a Kui Gradle dependency. Do not edit `.kui/`: it holds the checksums that updates compare against.
- Screens are a state class, events, and `after`, with no network code. Keep requests in a ViewModel or the app's equivalent, as `https://kui.tszones.com/docs/screens` shows.

### 5. Update instead of re-adding

To bring in a newer version while keeping the user's edits:

```bash
npx kui-kt@latest diff
npx kui-kt@latest update
```

`update` merges into files the user changed and reports what it cannot decide; screens are updated only when named. Never delete or replace the user's edits with a fresh registry file.

### 6. Compile and report

Compile the affected module with Gradle before reporting the work as done, for example `./gradlew :app:compileDebugKotlinAndroid` for an Android app or `./gradlew :shared:compileKotlinJvm` for a JVM target. Use a task that exists in this project. Report the exact task and its result. If Gradle cannot run here, say so instead of claiming it compiled.

## Ground rules

- Installed files belong to the user. Change them only when the task asks for it.
- Use accessible names on every control, and keep shared components in `commonMain`.
- Do not invent item names. Confirm each name with `search_items`, `list_components`, `npx kui-kt@latest list`, or the catalog in [reference.md](reference.md).
- When setup or a build fails, read `https://kui.tszones.com/docs/troubleshooting` before guessing.

[reference.md](reference.md) in this folder lists the components and screens, the CLI commands, `kui.json` fields, theme tokens, and links.
