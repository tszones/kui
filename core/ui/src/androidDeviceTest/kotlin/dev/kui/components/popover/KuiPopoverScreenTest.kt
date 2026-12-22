package dev.kui.components.popover

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Page and card are in different windows on Android. This looks at the screen, where both are. */
@OptIn(ExperimentalTestApi::class)
class KuiPopoverScreenTest {

    private val control = Color(0xFFFF0000)
    private val content = Color(0xFF00FF00)

    @Test
    fun theCardIsNextToItsControl() {
        for (at in listOf(Alignment.TopStart, Alignment.Center, Alignment.BottomEnd)) runComposeUiTest {
            setContent {
                KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                    // The page is under the system bars on Android 15 and newer, and the card stays clear of them.
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        KuiPopover(open = true, onOpenChange = {}, modifier = Modifier.align(at)) {
                            Box(Modifier.size(80.dp, 40.dp).background(control))
                            KuiPopoverContent { Box(Modifier.size(80.dp, 40.dp).background(content)) }
                        }
                    }
                }
            }
            waitForIdle()
            val (button, inside) = onScreen()
            val gap = with(density) {
                (if (at == Alignment.BottomEnd) button.top - inside.bottom else inside.top - button.bottom).toDp()
            }
            // 4dp to the card, and the 16dp around its content.
            assertTrue(abs(gap.value - 20f) <= 1.5f, "$at: $gap between $button and $inside")
        }
    }

    /** Where the two colors are. A window can reach the screen some frames after Compose is done. */
    private fun onScreen(): Pair<Rect, Rect> {
        val end = SystemClock.uptimeMillis() + 10_000
        while (true) {
            val screen = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val button = screen?.find(control)
            val inside = screen?.find(content)
            if (button != null && inside != null) return button to inside
            check(SystemClock.uptimeMillis() < end) { "not on the screen: control $button, content $inside" }
            Thread.sleep(100)
        }
    }

    private fun Bitmap.find(color: Color): Rect? {
        val pixels = IntArray(width * height)
        copy(Bitmap.Config.ARGB_8888, false).getPixels(pixels, 0, width, 0, 0, width, height)
        val found = Rect()
        for (y in 0 until height) for (x in 0 until width) {
            if (pixels[y * width + x] == color.toArgb()) found.union(x, y, x + 1, y + 1)
        }
        return found.takeIf { !it.isEmpty }
    }
}
