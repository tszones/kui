package dev.kui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import kotlin.math.abs

/** All colors drawn by this node, row by row. */
@OptIn(ExperimentalTestApi::class)
fun SemanticsNodeInteraction.drawnColors(): List<List<Color>> {
    val pixels = captureToImage().toPixelMap()
    return List(pixels.height) { y -> List(pixels.width) { x -> pixels[x, y] } }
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
