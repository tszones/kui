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
