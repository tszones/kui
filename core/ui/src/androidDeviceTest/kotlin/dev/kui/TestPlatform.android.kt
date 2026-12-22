package dev.kui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import android.view.inspector.WindowInspector
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.requestFocus
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.roundToInt

private fun SemanticsNodeInteraction.composeView() = (fetchSemanticsNode().root as ViewRootForTest).view

actual fun SemanticsNodeInteraction.captureImage(): ImageBitmap {
    if (Build.VERSION.SDK_INT >= 26) return captureToImage()

    // captureToImage copies pixels from the window, which needs API 26. Before that, draw the view into a bitmap.
    val node = fetchSemanticsNode()
    val view = composeView()
    val screen = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    InstrumentationRegistry.getInstrumentation().runOnMainSync { view.draw(Canvas(screen)) }
    val bounds = node.boundsInRoot
    return Bitmap.createBitmap(
        screen,
        bounds.left.roundToInt(),
        bounds.top.roundToInt(),
        bounds.width.roundToInt(),
        bounds.height.roundToInt(),
    ).asImageBitmap()
}

actual fun SemanticsNodeInteraction.focusFromKeyboard() {
    val view = composeView()
    InstrumentationRegistry.getInstrumentation().runOnMainSync { view.requestFocusFromTouch() }
    requestFocus()
}

actual val measuresEveryColor: Boolean = false

actual val shortcutKey: Key = Key.CtrlLeft

actual val popupsAreInTheSameWindow: Boolean = false

actual val pressBackKey: (() -> Unit)? = {
    waitForWindowFocus()
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
}

/** After a popup closes, the window below it gets the focus some frames later. A key pressed before that is lost. */
private fun waitForWindowFocus() {
    if (Build.VERSION.SDK_INT < 29) return
    val end = SystemClock.uptimeMillis() + 10_000
    var focused = false
    while (!focused) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            focused = WindowInspector.getGlobalWindowViews().any { it.hasWindowFocus() }
        }
        check(focused || SystemClock.uptimeMillis() < end) { "no window of the test has the focus" }
        if (!focused) Thread.sleep(20)
    }
}

actual val clicksMoveTheFocus: Boolean = false
