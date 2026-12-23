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
    requestFocus()
}

actual fun SemanticsNodeInteraction.waitForSoftKeyboard(shown: Boolean) {}

actual val measuresEveryColor: Boolean = true

actual val shortcutKey: Key =
    if (System.getProperty("os.name").startsWith("Mac")) Key.MetaLeft else Key.CtrlLeft

actual val popupsAreInTheSameWindow: Boolean = true

actual val pressBackKey: (() -> Unit)? = null

actual val clicksMoveTheFocus: Boolean = true
