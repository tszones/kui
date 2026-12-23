package dev.kui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.unit.DpRect

/** `captureToImage`, also on Android versions that do not have it. */
expect fun SemanticsNodeInteraction.captureImage(): ImageBitmap

/** `requestFocus` for someone who uses a keyboard. In touch mode, Android and iOS controls other than text fields refuse focus. */
expect fun SemanticsNodeInteraction.focusFromKeyboard()

/**
 * Waits until the on-screen keyboard is shown or hidden, where a phone opens one when a text field
 * takes focus. Elsewhere, and on phones that do not show one, this returns at once.
 */
expect fun SemanticsNodeInteraction.waitForSoftKeyboard(shown: Boolean)

/**
 * Whether to measure the colors of every theme and surface. They are the same on every system, so only
 * the desktop does. An Android emulator needs a second for each picture, which took it seven minutes.
 */
expect val measuresEveryColor: Boolean

/** The themes or surfaces to measure on this system. Elsewhere than on the desktop, one shows that colors are drawn and read correctly. */
fun <T> Collection<T>.toMeasure(): Collection<T> = if (measuresEveryColor) this else take(1)

/** The key for undo, copy, and paste: Command on Apple systems, Control elsewhere. */
expect val shortcutKey: Key

/** Whether a popup is drawn in the window of the page. On Android it has its own, which a picture of the page leaves out. */
expect val popupsAreInTheSameWindow: Boolean

/** Whether a control gets the focus when it is clicked with a mouse. Compose does that on the desktop and in the browser. */
expect val clicksMoveTheFocus: Boolean

/** Presses the back key of the device, on systems that have one. Call it from the test thread. */
expect val pressBackKey: (() -> Unit)?

/**
 * Where the node is on the screen, also outside of what clips it. To compare a node of the page with
 * one in a popup: on Android 14 and earlier the page starts below the status bar, but the popup of a
 * modal layer starts at the top of the screen, so positions in their roots differ.
 */
fun SemanticsNodeInteraction.boundsOnScreen(): DpRect {
    val node = fetchSemanticsNode()
    return with(node.layoutInfo.density) {
        val at = node.positionOnScreen
        DpRect(at.x.toDp(), at.y.toDp(), (at.x + node.size.width).toDp(), (at.y + node.size.height).toDp())
    }
}
