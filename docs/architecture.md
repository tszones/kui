# Architecture

Component source is written once, in `core/ui`, and copied twice: into `registry/` by a script, and from there into a user's project by the CLI.

```text
core/ui  →  registry  →  kui add  →  the user's project
```

## Parts

- `core/ui`: the Kotlin Multiplatform module where components are developed and tested, in the `dev.kui` package. User projects do not depend on it.
- `registry/`: the files that are distributed. The theme, each component, and each [screen](#screens) have an `item.json`, in which `dependencies` are Gradle modules and `registryDependencies` are other items. `registry.json` holds only what they share, so a new component does not touch it.
- `tooling/sync-registry.ts`: copies `core/ui`, and the screens from `examples/`, into `registry/`, or compares them with `--check`.
- `tooling/harness`: compares source and manifests with the Git base. It maps each registry target back to its Kotlin file and checks that the packages it references are installed with it, including transitive items. See [Checks](../CONTRIBUTING.md#checks).
- `tooling/build-registry.ts`: builds `registry/` into static JSON. See [registry.md](registry.md).
- `tooling/icons`: the pinned Lucide icons and what turns them into registry items. See [its README](../tooling/icons/README.md).
- `tooling/cli`: the `kui` command. See [cli.md](cli.md). `paths.ts` decides where files may go, `registry.ts` fetches and validates, `rewrite.ts` changes packages, `install.ts` plans and writes, `desktop.ts` finds the source set for desktop components, and `config.ts` handles `kui.json`. On a first run, `gradle.ts` reads the build, `detect.ts` and `setup.ts` choose the module and package, and `guide.ts` prints what is left to do. `svg.ts` turns SVG into Kotlin, for Lucide and for files of the user.
- `examples/`: one Kotlin file per component with the examples that everything below shows. See [Examples](#examples). `usage/` next to them has the code of "Usage" on the pages of the site: compiled, but not run or drawn.
- `apps/docs`: the documentation site, a Cloudflare Worker. It reads colors, versions, file lists, and source from `registry/` and `gradle/` at build time, and serves the registry at `/r/`.
- `tooling/android-starter`: builds the `my-app` project served at `/android.tgz`. It copies the Gradle files and platform entry points from `templates/kmp-app`, supplies a sign-in `App.kt`, and runs `kui add login-01` against the site’s registry. The archive includes `kui.json` and `.kui/` so users can import a theme or update components immediately.
- `apps/showcase`: a Compose for Desktop host with every component, included as an extra.
- `apps/mobile`: the phone and tablet showcase, all in `commonMain`: a searchable list of components, a page for each with the examples from `examples/`, three complete screens, and the screens of the registry.
- `apps/android`: the Android host for `apps/mobile`, with the Activity, the manifest, and the icon. It is the main Showcase app. It is separate because AGP 9 does not allow the multiplatform and `com.android.application` plugins in one module.

## Theme

`KuiTheme(appearance, colors, radius, spacing, motion, typography, controlSizes, highContrast, content)` provides six CompositionLocals: `KuiColors`, `KuiRadius`, `KuiSpacing`, `KuiMotion`, `KuiTypography`, and `KuiControlSizes`.

- Without `colors`, `Light` uses `KuiThemeDefaults.lightColors`, `Dark` uses `KuiThemeDefaults.darkColors`, and `System` follows `isSystemInDarkTheme()`. With `colors`, that palette is used as it is.
- `KuiThemeDefaults.kt` is the one file with values that make an app look like itself: four palettes, the radius, the spacing, and the control sizes. `kui add --theme` writes only this file differently, so a theme never touches the logic of a component. `registry/theme/themes.json` has the parts that a theme is put together from, and `tooling/cli/src/theme.ts` does it for the CLI and for the site.
- `KuiThemesContrastTest` checks every combination of those parts in Kotlin, the same way as the default palettes. It reads them from `themes.txt`, which `bun run registry:sync` writes.
- A hovered or pressed button fades towards the page. Where that would leave its label with too little contrast, `stateFill` moves the fill away from the label instead.
- Common code cannot read the contrast setting of the system, so the app passes `highContrast`. It picks a second pair of palettes; `apps/android` shows how to follow Android.
- Colors are semantic (background, primary, muted, border, ring, and so on), not a numbered scale.
- `destructive` is bright enough on dark palettes to be read as text and borders. As a fill behind a light label, Button, IconButton, and Badge use it at 60% there. `KuiDestructiveContrastTest` keeps text and labels at 4.5:1 or more.
- `input` and `ring` have a contrast of 3:1 with `background`, `card`, and `muted`; `border` is decoration and does not. An outline button uses `border`, because its label or icon identifies it. `KuiPaletteContrastTest` checks the palettes, and `KuiStateContrastTest` and `KuiFormControlContrastTest` check the drawn pixels of every control in every state.
- `Modifier.kuiFocusRing` draws the focus ring of a control outside of it, with a gap. It is therefore seen against the page, not against the fill of the control. When it appears it scrolls all of itself into view; otherwise Tab would scroll the control just to the edge of the window and cut the ring off. Rows and tabs, which have no space around them, draw it inside instead.
- `KuiMotion` with both durations at 0 turns animation off, including the spinner, the skeleton, the toasts, the popover, and everything modal.

- `KuiControlSizes` has two sets. `Default` suits a mouse. `Touch` is one step larger, with 16sp text in fields and rows of 44dp in menus; the Android showcase uses it. The text size of fields is unspecified in `Default`, so that fields follow `typography.body`.

## Icons

- An icon is an `ImageVector`, so it also works with `Image` and with the `Icon` of Material.
- Each icon is a file with an extension property of `KuiIcons`. What is not installed is not in the project, and therefore neither in code completion nor in the app.
- The file keeps the shapes and numbers of the SVG instead of one long path, so it can be read and edited. `kuiIcon` builds the vector the first time the icon is used.
- `LocalKuiContentColor` is the color for content at a place in the tree. Every component with a color of its own sets it for what is inside, as do the icon slots of text fields, and `KuiIcon` reads it.
- The size comes from `KuiControlSizes.icon`: 16dp, and 20dp with `Touch`. It does not grow with the system font size, like the icons of Android and of Material.
- `strokeWidth` copies the vector with other lines. Lucide lines are 2 units wide on a grid of 24, so at 16dp they are 1.33dp.
- `autoMirror` flips arrows, lists, and layout parts in right-to-left layouts. The list is in `tooling/icons/mirrored.ts`.
- Components draw their own small arrows and check marks with `Canvas` and do not depend on icons.

## Components

- `KuiButton` heights are minimums, so a label that wraps at a large system font size is not cut off. Only wrapped labels are centered: centering one line would move it by a fraction of a pixel.
- A loading `KuiButton` or `KuiIconButton` reports itself as disabled and ignores clicks, but its `clickable` stays enabled. Disabling it would drop keyboard focus, and the next Tab would start at the top of the window.
- `KuiCardFooter` and `KuiDialogFooter` are `FlowRow`s: at a large font size the actions continue on the next line.
- `KuiSemanticsTest` pins what each component tells a screen reader. `KuiLargeTextTest` lays them out 320dp wide at a font scale of 2, from left to right and from right to left.
- The font of a button label comes from `typography.label`. Its size comes from the button size.
- Borders, focus rings, the spinner, and the check mark are drawn with Foundation and `Canvas`.
- `KuiSpinner` is also the loading state of Button and IconButton, so installing either one brings it along.
- `KuiAlert` is one node for screen readers and a polite live region. Set `liveRegion` to assertive in `modifier` for something urgent.
- `components/modal` is the shared base of the modal components. It is `internal` and has its own registry item, `modal`, with the type `registry:lib`: it is installed with the components that need it, and the site does not list it. `KuiModalLayer` is a `Popup` as large as the window with a scrim, back, and no input while it closes. Up to Android 10 such a popup gets no insets although the system bars cover it, so panels use `kuiModalInsets()`, which finds the bars through the page. `kuiModalPane` handles focus and the name for screen readers, and `KuiModalStack` lays out header, scrolling content, and footer.
- Compose's `Dialog` has more parameters on each platform than in common code; from `commonMain` its scrim stays black at 60% on desktop and iOS, and its 200ms animation cannot be turned off. That is why the layer is a `Popup`.
- On Android a popup takes its direction and density from the system. The layer passes on those of the page, so an app that sets its own language or text size gets the same in a dialog.
- `KuiAlertDialog` is one function and not a set of parts, so that there is always a cancel button, it is always first, and it has focus.
- `KuiDrawer` has one position, in pixels, that dragging, settling, and closing all change. A list inside passes on what it does not use through nested scroll, but only while a finger is down: Compose reports the mouse wheel as user input, too, and a list that is still coasting must not pull the drawer along.
- `KuiToaster` is a box around the app and not a popup: a popup takes focus or lets clicks through to nothing on some platforms, and it would cover or be covered by modals in the order they open. On Android a modal is a window of its own, so `KuiModalLayer` draws the toasts once more on top of itself.
- On Android a popup takes back before the software keyboard does, and Compose asks for the lowest 200dp of each screen edge to be kept free of the back gesture. The layer therefore closes the keyboard first, and treats an edge swipe that arrives as touch input as back.
- `components/overlay` is the shared base of what floats next to a control. It is a registry item of the type `registry:lib`, like `modal`. See [Floating components](#floating-components).
- `KuiInput` is at least as high as a medium button. Border, padding, and icons are drawn in the text field's `decorator`, so the whole box is clickable and `modifier` applies to the input node.
- Compose text fields tell scroll containers only where the cursor is, so an on-screen keyboard would cover the lower border. `kuiTextFieldIntoView()` reports the whole field. A field above 200dp may not fit above the keyboard, and on a phone in landscape a small one may not either. For a field that is taller than 200dp or than the space it scrolls in, it reports the cursor with some space around it.
- `KuiPasswordInput` uses `BasicSecureTextField`. Copy and cut are off.
- In `KuiTextarea`, Tab and Shift+Tab move focus instead of inserting a tab.
- Checkbox, Switch, and RadioButton: with a null `onCheckedChange` or `onClick` they only draw their state. To make a whole row clickable, put `toggleable` or `selectable` on the row and pass the same `interactionSource` to the control, so that its focus ring still shows. The KDoc of each component has an example.
- `KuiAvatar` takes a ready painter from the app. The circle and its accessible name stay in place while the picture changes or falls back to initials or an icon.
- `KuiEmpty` centers its message and wraps the action slots. The host owns the list, scrolling, and data state, so the component can also sit inside a card.
- `KuiKbd` draws a group of key labels with one spoken name. The app handles the shortcut.
- `KuiButtonGroup` lays out independent actions. They share an outline and stack when a row no longer fits. Each enabled item keeps its own Tab stop and draws focus inside the outline.
- `KuiItem` measures its slots without intrinsic sizes, so lazy lists work in them. The trailing slot moves below the text when it is wider than half of the row, or a quarter with large type, and the two do not fit side by side.
- A row in a `KuiItemGroup` has the only click and focus, and its control gets `null` as callback. The focus ring is drawn inside the row, because the group clips what is outside.
- `KuiScrollbar` works out its position from the items before and after the ones on the screen, not from an estimated height of all of them. With rows of different heights an estimate changes on the way, and the thumb would jump.
- `KuiTable` composes every row and measures the content to find the width of a column. `KuiDataTable` is separate because it cannot do that: its columns have widths, and only the rows and columns on the screen are composed.
- `KuiDataTable` has one focus target. The current cell is state of the table, so it survives when its row leaves the screen, and Tab does not stop at every cell. The table never sorts, filters, or pages by itself.
- Backgrounds that fade in start from `accent` with an alpha of 0, not from `Color.Transparent`. That is black, and Compose mixes colors before it applies the alpha, so the row would darken on the way.
- `KuiTopBar`, `KuiTabBar`, and `KuiSidebar` draw their background behind the system bars and pad their content with `windowInsetsPadding`, which leaves out what a parent has consumed. Their lines are drawn inside the bar, so nothing moves when a line appears.
- The labels of a `KuiTabBar` share one size, the largest at which the longest one fits. `TextAutoSize` cannot do that: its `performLayout` measures the text of the node and ignores the text it is given. Each label therefore measures all of them with a `TextMeasurer`.
- `KuiTabBar` stays behind the software keyboard. Above it, the bar would take space from the text and put tabs next to the keys.
- `KuiSidebar` animates its width in the layout phase. Labels are laid out at the open width the whole time and fade, so their lines do not break differently while the width changes.
- On the desktop, Compose moves focus with Tab only. `KuiSidebar` and `KuiTabBar` handle the arrow keys and leave Tab alone.
- `components/rovingfocus` is for groups that are one stop for Tab, like `KuiTabs`. All controls but one refuse the focus (`canFocus`), and an arrow key makes another one the stop before it asks for the focus. The order is the one of the layout nodes, so there is no list to keep. In a scroll container the group goes inside, because the container takes Page Up and Page Down.
- The mark of `KuiTabs` is drawn, not laid out: it reads where the selected tab is, and slides there from where it was drawn last. The first selected tab is scrolled into view while the bar is measured, because an effect would do it one frame later.
- A `KuiToggleGroup` does not know whether one or several toggles can be on. What is put into it says so: screen readers read a `KuiToggleGroupItem` as a radio button and a `KuiToggle` as a button that is on or off.
- `KuiCollapsible` keeps the height it shows and changes it while measuring. A new target starts from that height, so a click or content that grows on the way does not make it jump. The content is laid out at its full height the whole time and cut off.
- `KuiCollapsible` answers a parent that asks for its height (`IntrinsicSize`) with the height of the moment, and remembers the height of the content. The parent then allows no more than the answer, which would keep a closed one closed.
- What is closed is not composed, so neither the Tab key nor a screen reader can find it. A `SaveableStateHolder` keeps its `rememberSaveable`.
- `KuiBreadcrumb` decides while measuring which pages fit. Pages that do not fit stay composed but are not placed, so they come back in the same frame when there is room. Neither the Tab key nor a screen reader finds them; the menu lists them.
- `KuiPagination` always shows as many places, all as wide as the last page, so the buttons stay under the pointer. Each page has a `key`, so the focus follows a page to another place.

### Window

`components/window` is the only component in `jvmMain`. It does nothing itself that the system can do: it says which part of the content is a title bar, and the system moves, snaps, and maximizes the window. A window that moves itself with `setLocation` loses snapping, and with it what each system adds over time.

- Each system has a `KuiWindowFrame`. `KuiWindowsFrame` answers the messages that ask what is at a point (`WM_NCHITTEST`) and how large the content is (`WM_NCCALCSIZE`), so the maximize button of Kui gets the snap layouts of Windows 11. `KuiMacFrame` keeps the window of macOS with its buttons and lets the content reach behind the title bar. `KuiLinuxFrame` has a window without a frame and asks the window manager to move or resize it (`_NET_WM_MOVERESIZE`).
- `KuiNativeCalls` calls the system with `java.lang.foreign`, by way of reflection: the files compile with JDK 17, and with an older Java than 21 `isAvailable` is `false`. Nothing needs JNA or the JetBrains Runtime.
- The light edge of a growing window has two causes. Java clears new space with the background of the AWT components, which are `#EEEEEE`, so all of them get the color of the theme. On Linux there is also a window inside of the window, which keeps that color whatever Java is told, so its background is set with Xlib.
- What a window does can only be seen on a screen. `WindowLab` in `jvmTest` uses a real one with a real pointer, and the Window workflow runs it on each system.

### Floating components

A popover is a layer as large as the window (`KuiFloatingLayer`, which is a `KuiModalLayer` without a scrim) that places its card itself. Compose's `Popup` can place a card too, but it behaves differently on each platform:

| | Desktop, iOS, web | Android |
| --- | --- | --- |
| Is | A layer in the same window | A window of its own, as large as its content |
| Shadow | Drawn whole | Cut off 8dp around the content |
| Input outside of it | A focusable popup takes all of it, and reports a press only | The same |
| A press that began on the page | After a focusable popup has opened, the page only hears of the release | Stays with the page, with all moves |
| Back | Escape, unless something in the popup used it | Back button and gesture, before the software keyboard gets it |
| When the page scrolls | Moves in the same frame | The window moves a frame later |
| When it closes | Keys go back to the page, whose focused control has not changed | The same |

With a layer as large as the window, shadows are whole, the card follows its control in the same frame everywhere, and one function decides where it goes.

- `KuiAnchoredPlacement` is that function, and knows nothing about Compose's layout. In this order: the wanted side, the opposite side if there is not enough room, then a shift along the control to stay in the window. `Start` and `End` fall back to below and above. The height is limited to the room there is. With less than 160dp on both sides, the card covers the control.
- An open card stays on its side while it fits there. Otherwise a list that is being filtered would jump from one side to the other.
- `KuiAnchored` measures the card and places it in the same layout pass, so no frame shows it in the wrong place. It is invisible until the position of the control is known.
- System bars, cutouts, and the software keyboard count as edges of the window (`WindowInsets.safeDrawing`).
- Up to Android 10, a popup that covers the screen gets no insets, although the system bars cover it. `kuiModalInsets()` finds the bars through the page, which either has insets or begins and ends at the bars.
- Before Compose 1.11, a popup on Android is not higher than the window without its system bars, also in an app that draws behind them. From the top it ended above the bottom edge, with the page showing below a drawer. A `KuiModalLayer` with `coversBottom` is moved down by what is missing, so the strip is at the status bar instead. Menus and popovers have no scrim, and stay at the top.
- Positions in two windows can only be compared on the screen (`positionOnScreen`). Below Android 15, the page of an app that is not edge to edge begins under the status bar, and the layer at the top of the screen.
- A mouse closes the card when it is pressed outside, a finger when it is lifted without having moved.

### Menus

`components/menu` has the items of a menu and what all menus share. `KuiSelect` uses it as well.

- The current row has the real keyboard focus, also when the mouse put it there, so screen readers follow. If the mouse is on none, the card has the focus and still gets the keys.
- The mouse is handled once, for the whole layer, not by each row. A press can begin on the button and end on a row, and the way to a submenu may cross other rows: the menu waits while the mouse is inside the triangle between where it left the row and the submenu.
- While a mouse button is down, Compose for desktop reports its moves to nobody once a popup with focus opens. A menu that opens on a press therefore takes the focus when the button is let go (`takesFocus` of `KuiModalLayer`).
- Rows scroll into view for the keyboard only. With the mouse, the next row would move under it, and then the next.
- An item is chosen when the key comes up. Otherwise the repeats of a held key would press the button that has the focus once the menu is closed.
- `KuiSelect` declares its options in a builder instead of composing them. It therefore knows them while it is closed, for the arrow keys and typing, and composes only the rows that can be seen.
- `KuiTooltip` is a popup as large as its text, unlike the others. A layer as large as the window would take the input of the page.

### Text fields with `value` and `onValueChange`

Compose 1.13.0 deprecates `BasicTextField(value, onValueChange)`, so the fields are built on `TextFieldState`. `KuiControlledText` in `KuiTextFieldSupport.kt` adds the `value` / `onValueChange` form on top:

- Each edit is reported once. If the caller still passes a different `value` on the next frame, the field goes back to `value`.
- An edit that has not been reported yet is never replaced by an old `value`, so fast typing loses nothing.
- A replacement from outside changes only the part that differs, which keeps the cursor in place. It also clears the undo history.
- Edits are reported before an input method action runs, so a submit handler reads the latest text.

As with the old API, `value` must be updated synchronously in `onValueChange`. If the text lives in asynchronous state, use the overload that takes a `TextFieldState`.

### Scaffold

`KuiScaffold` turns one list of pages into a tab bar, a narrow sidebar, or a full one.

- The page is always at the same place in the composition. Only what is around it changes, so the page keeps its state and scroll position when the window is resized.
- The bars slide by a fraction that is read during layout. A page is laid out again while they move, and not composed again.
- The page is laid out above the keyboard instead of getting it as padding. A focused text field in any scrolling page then moves into view.
- What the bars and the keyboard cover is consumed as window insets. `CoveredInsets` holds these sizes and is read during layout, after the bars have been measured. The `PaddingValues` of the page are what is left of `safeDrawing`.
- A scaffold inside another one, without `navigation` of its own, follows the layout of the outer one.

### App shell

`KuiAppShell` is the ready-made frame on top of `KuiScaffold`: one list of `KuiAppShellItem`s with a `selectedKey`, an optional title and actions in `KuiTopBar`, and page content. It maps `breakpoint` (720dp by default) to both of the scaffold's breakpoints, so a narrow window gets the tab bar and a wide one gets the labeled sidebar. Counts become `KuiCountBadge`s, and the page is the same slot with the same insets.

## Examples

An example is a public composable without parameters in `examples/src/commonMain`. Gradle lists them in the generated `ExampleGroups`, which has every example with its name. Four things are made from it:

- Both Showcase apps, Android and desktop, show the running examples.
- The screenshot test draws each one in light, dark, with text at 200%, and right to left, and compares it with `examples/screenshots`.
- `renderPictures` draws each one for the site.
- `wasmJs` compiles them all into one WebAssembly app for the site. It exports `start`, `mount`, `setDark`, `click`, and `focus`, and every preview on a page is a `ComposeViewport` in that app.

The picture and the running version on the site have to match to the pixel, because one replaces the other while someone is looking at it. Three things make that work. Both lay the example out at one of three fixed widths (`PreviewWidths`) instead of the width of the page. Both use the font in `examples/font`, which has the characters of the Latin subset only; for anything else, such as Chinese or emoji, the running version downloads a Noto font from Google Fonts when it is typed. And the example sits on whole pixels in both.

If the first control of an example opens something, the picture is of the whole window with that open, drawn with `PreviewWindow`, which is also what runs on the site. `mount` clicks the same point without animation before the running version is shown, or lets the mouse rest there for a tooltip. It stays closed when that would cover something else in the example, such as the next field of a form, and when it is still loading. When a text field in it takes the keyboard, as in a combobox, the mouse over the picture only loads the example, and a click runs it. The page would otherwise lose the focus as soon as the mouse is there. Where things open can depend on the width of the window. So there is a picture for each width that phones, tablets, and desktops get, and the page gives the running version the next larger one and cuts off up to 7px at the sides.

Compose for the web keeps the Tab key inside its canvas. `Focus.kt` in `wasmJsMain` lets it leave, so a keyboard user can move through a preview and on to the rest of the page.

## Screens

A screen is a whole page made from the components, such as `login-01`. `kui add` copies it like a component, but it is written in `examples/`, not in `core/ui`: it is an example that people keep, and it may use anything a user can install, single icons included, which `core/ui` does not have.

- `examples/src/commonMain/kotlin/dev/kui/screens/<name>` is what users get. `bun run registry:sync` copies it to `registry/screens/<name>/files`.
- `examples/src/commonMain/kotlin/dev/kui/previews/<Name>.kt` runs it with made-up data for the site and is not installed. It answers after a moment, like a server.

Every screen is one state class, one sealed interface with the events, and one function that draws the state. `after(event)` is the next state and holds what does not need a server: taking over what was typed, checking it, opening and closing. It is a plain function, so its rules are tested without a user interface, and the preview and the `ViewModel` of a user share it. Leaving it out would leave every user to write the same twenty lines first. The other way round, a `ViewModel` in the files would need a library that not every project has.

A screen reads the width it has, not the device. Its page on the site shows it in three windows (`ScreenSize`), as pictures that become the running screen like the examples, but scaled as a whole, so that a desktop window keeps its layout in less space.

## Versions

| Tool | Version |
| --- | --- |
| JDK | 17 |
| Kotlin | 2.5.0 |
| Compose Multiplatform | 1.13.0 |
| Gradle | 9.8.1 |
| Android Gradle Plugin | 9.4.1 |

The Android target uses `com.android.kotlin.multiplatform.library` with a `kotlin { android { ... } }` block. It compiles against API 37.2 because Compose 1.13.0 requires 37.1 or later.

These are the versions this repository is developed with. Projects can be older: [tooling/compat](../tooling/compat/README.md) builds and tests every item with older Compose versions, and `minCompose` in the registry says how far back each one goes.
