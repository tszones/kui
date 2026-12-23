package dev.kui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.requestFocus

@OptIn(ExperimentalTestApi::class)
actual fun SemanticsNodeInteraction.captureImage(): ImageBitmap = captureToImage()

@OptIn(ExperimentalTestApi::class)
actual fun SemanticsNodeInteraction.focusFromKeyboard() {
    // A pointer press leaves Compose on iOS in touch mode, where a selectable or clickable control
    // does not take focus. Someone who uses the keyboard leaves touch mode first.
    requestKeyboardInputMode()
    requestFocus()
}

actual fun SemanticsNodeInteraction.waitForSoftKeyboard(shown: Boolean) {}

actual val measuresEveryColor: Boolean = false

actual val shortcutKey: Key = Key.MetaLeft

actual val popupsAreInTheSameWindow: Boolean = true

actual val pressBackKey: (() -> Unit)? = null

actual val clicksMoveTheFocus: Boolean = false
