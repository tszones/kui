package dev.kui.showcase

import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState

/** [keys] is how it is written, on macOS and elsewhere. */
internal enum class Shortcut(val title: String, private val mac: String, private val other: String) {
    Search("Search", "⌘K", "Ctrl+K"),
    Back("Back", "⌘[", "Alt+Left"),
    Forward("Forward", "⌘]", "Alt+Right"),
    Sidebar("Show or hide the sidebar", "⌘B", "Ctrl+B"),
    Theme("Theme", "⌘,", "Ctrl+,"),
    Appearance("Light or dark", "⇧⌘L", "Ctrl+Shift+L"),
    LargerText("Larger text", "⌘+", "Ctrl++"),
    SmallerText("Smaller text", "⌘−", "Ctrl+−"),
    ActualText("Normal text", "⌘0", "Ctrl+0"),
    Help("Keyboard shortcuts", "⌘/", "Ctrl+/"),
    Fullscreen("Fullscreen", "⌃⌘F", "F11"),
    Quit("Quit", "⌘Q", "Ctrl+Q"),
    ;

    val keys: String get() = if (isMac) mac else other
}

internal fun shortcutFor(event: KeyEvent): Shortcut? {
    if (event.type != KeyEventType.KeyDown) return null
    if (isMac) {
        // The menu bar has the others, and the system has quit and fullscreen.
        val command = event.isMetaPressed && !event.isCtrlPressed && !event.isAltPressed
        return when {
            command && event.key == Key.F && !event.isShiftPressed -> Shortcut.Search
            command && event.key == Key.Equals && event.isShiftPressed -> Shortcut.LargerText
            else -> null
        }
    }
    // AltGr is Ctrl and Alt on Windows, and types characters.
    val modifiers = Triple(event.isCtrlPressed, event.isAltPressed, event.isShiftPressed)
    return when (modifiers) {
        Triple(false, false, false) -> Shortcut.Fullscreen.takeIf { event.key == Key.F11 }
        Triple(false, true, false) -> when (event.key) {
            Key.DirectionLeft -> Shortcut.Back
            Key.DirectionRight -> Shortcut.Forward
            else -> null
        }
        Triple(true, false, true) -> when (event.key) {
            Key.L -> Shortcut.Appearance
            // "+" is above "=" on many keyboards.
            Key.Equals, Key.Plus -> Shortcut.LargerText
            else -> null
        }
        Triple(true, false, false) -> when (event.key) {
            Key.K, Key.F -> Shortcut.Search
            Key.B -> Shortcut.Sidebar
            Key.Comma -> Shortcut.Theme
            Key.Equals, Key.Plus, Key.NumPadAdd -> Shortcut.LargerText
            Key.Minus, Key.NumPadSubtract -> Shortcut.SmallerText
            Key.Zero, Key.NumPad0 -> Shortcut.ActualText
            Key.Slash -> Shortcut.Help
            Key.Q -> Shortcut.Quit
            else -> null
        }
        else -> null
    }
}

/** The character that comes after a shortcut, such as the comma of Ctrl+comma. It would land in a text field. */
internal fun typedByShortcut(event: KeyEvent): Boolean =
    event.type == KeyEventType.Unknown && !event.isAltPressed && (if (isMac) event.isMetaPressed else event.isCtrlPressed)

/** Always true: the key is used up. */
internal fun ShowcaseState.run(shortcut: Shortcut, window: WindowState, exit: () -> Unit): Boolean {
    when (shortcut) {
        Shortcut.Search -> startSearch()
        Shortcut.Back -> pages.back()
        Shortcut.Forward -> pages.forward()
        Shortcut.Sidebar -> toggleSidebar()
        Shortcut.Theme -> themeOpen = !themeOpen
        Shortcut.Appearance -> toggleAppearance()
        Shortcut.LargerText -> changeTheme(theme.copy(textSize = theme.textSize.nextTextSize(up = true)))
        Shortcut.SmallerText -> changeTheme(theme.copy(textSize = theme.textSize.nextTextSize(up = false)))
        Shortcut.ActualText -> changeTheme(theme.copy(textSize = 100))
        Shortcut.Help -> dialog = Dialog.Shortcuts
        Shortcut.Fullscreen -> window.placement =
            if (window.placement == WindowPlacement.Fullscreen) WindowPlacement.Floating else WindowPlacement.Fullscreen
        Shortcut.Quit -> exit()
    }
    return true
}

/** The menus at the top of the screen. Their keys come from here and not from [shortcutFor], or they would count twice. */
@Composable
internal fun FrameWindowScope.MacMenuBar(app: ShowcaseState, window: WindowState, exit: () -> Unit) {
    val browser = LocalUriHandler.current
    MenuBar {
        Menu("Go") {
            Item("Home", onClick = { app.pages.open(Home) })
            Item("Search", shortcut = KeyShortcut(Key.K, meta = true), onClick = app::startSearch)
            Separator()
            Item("Back", enabled = app.pages.canGoBack, shortcut = KeyShortcut(Key.LeftBracket, meta = true), onClick = app.pages::back)
            Item(
                "Forward",
                enabled = app.pages.canGoForward,
                shortcut = KeyShortcut(Key.RightBracket, meta = true),
                onClick = app.pages::forward,
            )
        }
        Menu("View") {
            Item("Sidebar", shortcut = KeyShortcut(Key.B, meta = true), onClick = app::toggleSidebar)
            Item("Light or Dark", shortcut = KeyShortcut(Key.L, meta = true, shift = true), onClick = app::toggleAppearance)
            Separator()
            Item("Larger Text", shortcut = KeyShortcut(Key.Equals, meta = true), onClick = { app.run(Shortcut.LargerText, window, exit) })
            Item("Smaller Text", shortcut = KeyShortcut(Key.Minus, meta = true), onClick = { app.run(Shortcut.SmallerText, window, exit) })
            Item("Normal Text", shortcut = KeyShortcut(Key.Zero, meta = true), onClick = { app.run(Shortcut.ActualText, window, exit) })
        }
        Menu("Help") {
            Item("Keyboard Shortcuts", shortcut = KeyShortcut(Key.Slash, meta = true), onClick = { app.dialog = Dialog.Shortcuts })
            Item("Documentation", onClick = { browser.open(Site) })
        }
    }
}
