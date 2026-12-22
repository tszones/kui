# Architecture

Component source is written once, in `core/ui`, and copied twice: into `registry/` by a script, and from there into a user's project by the CLI.

```text
core/ui  →  registry  →  kui add  →  the user's project
```

## Parts

- `core/ui`: the Kotlin Multiplatform module where components are developed and tested, in the `dev.kui` package. User projects do not depend on it.
- `registry/`: the files that are distributed, and `registry.json`. `dependencies` are Gradle modules; `registryDependencies` are other items.
- `tooling/sync-registry.ts`: copies `core/ui` into `registry/`, or compares them with `--check`.
- `tooling/build-registry.ts`: builds `registry/` into static JSON. See [registry.md](registry.md).
- `tooling/cli`: the `kui` command. See [cli.md](cli.md). `paths.ts` decides where files may go, `registry.ts` fetches and validates, `rewrite.ts` changes packages, `install.ts` plans and writes, and `config.ts` handles `kui.json`. On a first run, `gradle.ts` reads the build, `detect.ts` and `setup.ts` choose the module and package, and `guide.ts` prints what is left to do.
- `examples/`: one Kotlin file per component with the examples that everything below shows. See [Examples](#examples).
- `apps/docs`: the documentation site, a Cloudflare Worker. It reads colors, versions, file lists, and source from `registry/` and `gradle/` at build time, and serves the registry at `/r/`.
- `apps/showcase`: a Compose for Desktop app with every component.
- `apps/mobile`: the phone showcase, all in `commonMain`: a searchable list of components, a page for each with the examples from `examples/`, and three complete screens.
- `apps/android`: the Android host for `apps/mobile`, with the Activity, the manifest, and the icon. It is separate because AGP 9 does not allow the multiplatform and `com.android.application` plugins in one module.

## Theme

`KuiTheme(appearance, colors, radius, spacing, motion, typography, controlSizes, highContrast, content)` provides six CompositionLocals: `KuiColors`, `KuiRadius`, `KuiSpacing`, `KuiMotion`, `KuiTypography`, and `KuiControlSizes`.

- Without `colors`, `Light` uses `neutralLightColors()`, `Dark` uses `neutralDarkColors()`, and `System` follows `isSystemInDarkTheme()`. With `colors`, that palette is used as it is.
- Common code cannot read the contrast setting of the system, so the app passes `highContrast`. It picks a second pair of palettes; `apps/android` shows how to follow Android.
- Colors are semantic (background, primary, muted, border, ring, and so on), not a numbered scale.
- `destructive` is bright enough on dark palettes to be read as text and borders. As a fill behind a light label, Button, IconButton, and Badge use it at 60% there. `KuiDestructiveContrastTest` keeps text and labels at 4.5:1 or more.
- `input` and `ring` have a contrast of 3:1 with `background`, `card`, and `muted`; `border` is decoration and does not. An outline button uses `border`, because its label or icon identifies it. `KuiPaletteContrastTest` checks the palettes, and `KuiStateContrastTest` and `KuiFormControlContrastTest` check the drawn pixels of every control in every state.
- `Modifier.kuiFocusRing` draws the focus ring of every control outside of it, with a gap. It is therefore seen against the page, not against the fill of the control. When it appears it scrolls all of itself into view; otherwise Tab would scroll the control just to the edge of the window and cut the ring off.
- `KuiMotion` with both durations at 0 turns animation off, including the spinner, the skeleton, and the dialog.

- `KuiControlSizes` has two sets. `Default` suits a mouse. `Touch` is one step larger, with 16sp text in fields; the Android showcase uses it. The text size of fields is unspecified in `Default`, so that fields follow `typography.body`.

## Components

- `KuiButton` heights are minimums, so a label that wraps at a large system font size is not cut off. Only wrapped labels are centered: centering one line would move it by a fraction of a pixel.
- A loading `KuiButton` or `KuiIconButton` reports itself as disabled and ignores clicks, but its `clickable` stays enabled. Disabling it would drop keyboard focus, and the next Tab would start at the top of the window.
- `KuiCardFooter` and `KuiDialogFooter` are `FlowRow`s: at a large font size the actions continue on the next line.
- `KuiSemanticsTest` pins what each component tells a screen reader. `KuiLargeTextTest` lays them out 320dp wide at a font scale of 2, from left to right and from right to left.
- The font of a button label comes from `typography.label`. Its size comes from the button size.
- Borders, focus rings, the spinner, and the check mark are drawn with Foundation and `Canvas`.
- `KuiSpinner` is also the loading state of Button and IconButton, so installing either one brings it along.
- `KuiAlert` is one node for screen readers and a polite live region. Set `liveRegion` to assertive in `modifier` for something urgent.
- `components/modal` is the shared base of the modal components. It is `internal` and has its own registry item, `modal`, with the type `registry:lib`: it is installed with the components that need it, and the site does not list it. `KuiModalLayer` is a `Popup` as large as the window with a scrim, back, and no input while it closes. `kuiModalPane` handles focus and the name for screen readers, and `KuiModalStack` lays out header, scrolling content, and footer.
- Compose's `Dialog` has more parameters on each platform than in common code; from `commonMain` its scrim stays black at 60% on desktop and iOS, and its 200ms animation cannot be turned off. That is why the layer is a `Popup`.
- On Android a popup takes its direction and density from the system. The layer passes on those of the page, so an app that sets its own language or text size gets the same in a dialog.
- `KuiAlertDialog` is one function and not a set of parts, so that there is always a cancel button, it is always first, and it has focus.
- `KuiDrawer` has one position, in pixels, that dragging, settling, and closing all change. A list inside passes on what it does not use through nested scroll, but only while a finger is down: Compose reports the mouse wheel as user input, too, and a list that is still coasting must not pull the drawer along.
- `KuiToaster` is a box around the app and not a popup: a popup takes focus or lets clicks through to nothing on some platforms, and it would cover or be covered by modals in the order they open. On Android a modal is a window of its own, so `KuiModalLayer` draws the toasts once more on top of itself.
- On Android a popup takes back before the software keyboard does, and Compose asks for the lowest 200dp of each screen edge to be kept free of the back gesture. The layer therefore closes the keyboard first, and treats an edge swipe that arrives as touch input as back.
- `KuiInput` is at least as high as a medium button. Border, padding, and icons are drawn in the text field's `decorator`, so the whole box is clickable and `modifier` applies to the input node.
- Compose text fields tell scroll containers only where the cursor is, so an on-screen keyboard would cover the lower border. `kuiTextFieldIntoView()` reports the whole field. Above 200dp it reports the cursor with some space around it, because such a field may not fit above the keyboard.
- `KuiPasswordInput` uses `BasicSecureTextField`. Copy and cut are off.
- In `KuiTextarea`, Tab and Shift+Tab move focus instead of inserting a tab.
- Checkbox, Switch, and RadioButton: with a null `onCheckedChange` or `onClick` they only draw their state. To make a whole row clickable, put `toggleable` or `selectable` on the row and pass the same `interactionSource` to the control, so that its focus ring still shows. The KDoc of each component has an example.

### Text fields with `value` and `onValueChange`

Compose 1.13.0 deprecates `BasicTextField(value, onValueChange)`, so the fields are built on `TextFieldState`. `KuiControlledText` in `KuiTextFieldSupport.kt` adds the `value` / `onValueChange` form on top:

- Each edit is reported once. If the caller still passes a different `value` on the next frame, the field goes back to `value`.
- An edit that has not been reported yet is never replaced by an old `value`, so fast typing loses nothing.
- A replacement from outside changes only the part that differs, which keeps the cursor in place. It also clears the undo history.
- Edits are reported before an input method action runs, so a submit handler reads the latest text.

As with the old API, `value` must be updated synchronously in `onValueChange`. If the text lives in asynchronous state, use the overload that takes a `TextFieldState`.

## Examples

An example is a public composable without parameters in `examples/src/commonMain`. Gradle lists them in the generated `ExampleGroups`, which has every example with its name. Four things are made from it:

- Both Showcase apps, desktop and Android, show the running examples.
- The screenshot test draws each one in light, dark, with text at 200%, and right to left, and compares it with `examples/screenshots`.
- `renderPictures` draws each one for the site.
- `wasmJs` compiles them all into one WebAssembly app for the site. It exports `start`, `mount`, `setDark`, and `focus`, and every preview on a page is a `ComposeViewport` in that app.

The picture and the running version on the site have to match to the pixel, because one replaces the other while someone is looking at it. Three things make that work. Both lay the example out at one of three fixed widths (`PreviewWidths`) instead of the width of the page. Both use the font in `examples/font`, which has the characters of the Latin subset only; for anything else, such as Chinese or emoji, the running version downloads a Noto font from Google Fonts when it is typed. And the example sits on whole pixels in both.

Compose for the web keeps the Tab key inside its canvas. `Focus.kt` in `wasmJsMain` lets it leave, so a keyboard user can move through a preview and on to the rest of the page.

## Versions

| Tool | Version |
| --- | --- |
| JDK | 17 |
| Kotlin | 2.5.0 |
| Compose Multiplatform | 1.13.0 |
| Gradle | 9.8.1 |
| Android Gradle Plugin | 9.4.1 |

The Android target uses `com.android.kotlin.multiplatform.library` with a `kotlin { android { ... } }` block. It compiles against API 37.2 because Compose 1.13.0 requires 37.1 or later.
