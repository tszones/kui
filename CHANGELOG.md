# Changelog

The versions here are those of [`kui-kt`](https://www.npmjs.com/package/kui-kt), the command that copies components into your project. Components do not wait for one: `npx kui-kt@latest add` always installs what is on [kui.tszones.com](https://kui.tszones.com), and `npx kui-kt@latest list` shows it.

Each version is also a [release on GitHub](https://github.com/tszones/kui/releases).

## 0.9.1

- `kui add` now skips installation records for unrelated items and reads each unchanged record only once, even when several components share a dependency.

## 0.9.0

- `--theme` takes the names that [Themes](https://kui.tszones.com/themes) makes from the CSS variables of tweakcn or shadcn/ui. They start with `css.` and carry every color and the corners.

## 0.8.0

- `--theme` chooses the colors, corners, and sizes of your app: `npx kui-kt@latest init --theme cool-blue-round` for a new project, and `npx kui-kt@latest add theme --theme cool-blue-round` for one that has components. A name is made of grays, a color, corners, and sizes, and leaves out what stays as it is. Six digits such as `7c3aed` give a color of your own. [Design tokens](https://kui.tszones.com/docs/theming#choose-a-theme) lists the names.
- Only `KuiThemeDefaults.kt` changes. If you have edited it, `add` leaves it alone and prints the `kui update` that merges the new theme with your changes.
- The theme is saved in `kui.json`, so later updates keep it.
- For a color that is hard to read, the command says where, and names the nearest one that is not.

## 0.7.0

- `add` can install whole pages, called [screens](https://kui.tszones.com/screens): `npx kui-kt@latest add login-01`. A screen comes with every component and icon it uses, and is made of a state class and a function that draws it, without network requests and without a library. [Screens](https://kui.tszones.com/docs/screens) shows how to connect one to your data.
- Screens go into `ui/screens`. New `kui.json` files have the field `screensDir` for another place, and older files work as they are.
- `update` leaves screens alone, because they are pages of your app, and says when there is a new version. `kui update login-01` merges it.

## 0.6.1

- In a module with Material 3, the first `add` says where `KuiTheme` goes and links to the new guide, [Using Kui with Material](https://kui.tszones.com/docs/material).
- After the first component, the code that `add` prints no longer has `KuiTheme` around it. Pasted into an app that has its own colors, that put the neutral ones back.
- When a component needs a newer Kotlin and the project has a KSP for the old one, the output says that KSP has to follow.
- *Needed by* names every component you asked for. One that another of them brings along was left out.
- `add` no longer stops at a component you changed when another one needs it and there is no newer version. Your file stays, and the command succeeds.
- When a component you already have is only older than what a new one needs, `add` says so and prints the `update` to run. It called that a conflict, as if you had changed the file.

## 0.6.0

- `add` can install components that exist for the desktop alone. The first one is [Window](https://kui.tszones.com/docs/components/window), a window with a title bar of your own: `npx kui-kt@latest add window`. In a multiplatform project its files go into `jvmMain` or `desktopMain`, and what it shares with other components stays in `commonMain`. In a project for Android only, `add` writes nothing and says why.
- What `add` prints for a desktop project no longer brings in Material. With Compose 1.13.0 or newer, `foundation` is enough. Before that, `compose.desktop.currentOs` is printed without its Material part.

## 0.5.1

- Without a terminal, as in a script or an AI agent, `update` no longer merges into files that are not committed to git. It writes nothing and says to commit first or add `--yes`. Everything else still works without a question.
- With `pnpm dlx` and `yarn dlx`, the commands that `kui` prints name its version instead of `@latest`. Both package managers pass over versions that are less than a day old, so `@latest` could run an older version. For the same reason, start it with `pnpm dlx kui-kt@0.5.1`.

## 0.5.0

- `npx kui-kt@latest update` brings installed components up to date and keeps your changes. Files you did not touch are replaced. Files you edited are merged with the new version, and if you and Kui changed the same lines, both stay in the file between conflict markers for you to choose. It shows what it is going to do and asks first. See [Updating components](https://kui.tszones.com/docs/updating).
- `npx kui-kt@latest diff` shows which components have updates and which files you changed. Add a name to see the changes line by line, or `--json` for a script.
- This also works for components that an earlier version installed: the version you have is found by comparing your files.
- `add` now writes what it installed to `.kui/`. Commit that folder with your code.
- New `kui.json` files no longer have `platform`, which nothing used. A file that has it still works. If somebody on your team runs an older version of the command on a new file, add `"platform": "multiplatform"`.

## 0.4.2

- The code that `add` prints for Select has the import of `KuiSelect`. Imports of functions with a type parameter were missing.

## 0.4.1

- The command can read a `registry/` folder that keeps one `item.json` per component, as this repository now does. Nothing changes when you install from the published registry.

## 0.4.0

- You no longer need the newest Compose. Almost every component works with Compose 1.8.0, Kotlin 2.0.21, and, on Android, `compileSdk` 35. Dialog needs Compose 1.10.0.
- When something in your project is too old, `add` names the component and the version it needs. It only asks for what the components you chose need.

## 0.3.0

- Icons, one at a time: `npx kui-kt@latest add icon/search` copies a single [Lucide](https://lucide.dev/icons) icon as a short Kotlin file. Your app and code completion contain only the icons you added. A typo prints the closest names.
- Your own drawings too: `npx kui-kt@latest add ./logo.svg` turns an SVG file into the same kind of Kotlin file.
- `KuiIcon` takes its color from the button, alert, or card around it, and its size from the theme.
- 188 icons that point backward or forward flip in right-to-left layouts.

## 0.2.0

- `add` works on the first run in a plain Android, desktop, or multiplatform project. It finds the module and package by itself and asks when there are several. 0.1.0 could copy the files to a folder that Gradle never compiled.
- After an install it prints what your project still lacks, and code that uses the component with your own package name.
- `--source-dir` sets the place by hand.

## 0.1.0

- First release.
