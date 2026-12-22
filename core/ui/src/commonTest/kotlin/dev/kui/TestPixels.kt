package dev.kui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import kotlin.math.abs
import kotlin.math.roundToInt

/** The colors drawn by this node, row by row: one for each dp, whatever the density of the screen. */
fun SemanticsNodeInteraction.drawnColors(): List<List<Color>> {
    val density = fetchSemanticsNode().layoutInfo.density.density
    val pixels = captureImage().toPixelMap()
    fun middle(dp: Int) = ((dp + 0.5f) * density).toInt()
    return List((pixels.height / density).roundToInt()) { y ->
        List((pixels.width / density).roundToInt()) { x ->
            pixels[middle(x).coerceAtMost(pixels.width - 1), middle(y).coerceAtMost(pixels.height - 1)]
        }
    }
}

/** The pixel where a control 8dp inside this node draws the left edge of its focus ring. */
fun SemanticsNodeInteraction.focusRingPixel(): Color = drawnColors()[16][5]

fun Color.isCloseTo(other: Color): Boolean =
    abs(red - other.red) < 0.02f && abs(green - other.green) < 0.02f && abs(blue - other.blue) < 0.02f

/** WCAG 2 contrast ratio between two opaque colors. */
fun contrast(a: Color, b: Color): Float {
    val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
    return (light + 0.05f) / (dark + 0.05f)
}
