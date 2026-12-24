package dev.kui.components.window

import androidx.compose.ui.awt.ComposeWindow

/**
 * The window before Java 21, or wherever Java may not call the system. It has no frame of the
 * system: the app draws the title bar, its buttons, and the border.
 *
 * Java moves the window while the bar is dragged, Compose resizes it by its edges, and the buttons
 * of [KuiTitleBar] maximize, minimize, and close it. It does not snap at the edges of the screen,
 * cast a shadow, or open the window menu of the system.
 */
internal class KuiJavaFrame(window: ComposeWindow) : KuiWindowFrame(window) {
    override val customTitleBar get() = true
    override val customControls get() = true
    override val undecorated get() = true
}
