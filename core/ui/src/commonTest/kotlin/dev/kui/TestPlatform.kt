package dev.kui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsNodeInteraction

/** `captureToImage`, also on Android versions that do not have it. */
expect fun SemanticsNodeInteraction.captureImage(): ImageBitmap

/** `requestFocus` for someone who uses a keyboard. In touch mode, Android controls other than text fields refuse focus. */
expect fun SemanticsNodeInteraction.focusFromKeyboard()

/** The key for undo, copy, and paste: Command on Apple systems, Control elsewhere. */
expect val shortcutKey: Key

/** Whether a popup is drawn in the window of the page. On Android it has its own, which a picture of the page leaves out. */
expect val popupsAreInTheSameWindow: Boolean

/** Presses the back key of the device, on systems that have one. Call it from the test thread. */
expect val pressBackKey: (() -> Unit)?
