package dev.kui.components.modal

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals

/** Sizes of a phone with Android 15: a status bar of 136 pixels and a navigation bar of 63. */
class KuiModalInsetsTest {
    private val page = Rect(0f, 0f, 1080f, 2400f)
    private val bars = 136 + 63

    @Test
    fun aLayerWithoutTheHeightOfTheBarsMovesDown() {
        assertEquals(199, missingHeight(page, Rect(0f, 0f, 1080f, 2201f), bars))
    }

    @Test
    fun aLayerAsLargeAsThePageStays() {
        assertEquals(0, missingHeight(page, page, bars))
    }

    @Test
    fun aLayerAboveTheKeyboardStays() {
        assertEquals(0, missingHeight(page, Rect(0f, 0f, 1080f, 1400f), bars))
    }

    @Test
    fun aLayerBelowTheStatusBarStays() {
        assertEquals(0, missingHeight(page, Rect(0f, 136f, 1080f, 2337f), bars))
    }

    @Test
    fun aLayerLargerThanThePageStays() {
        assertEquals(0, missingHeight(Rect(0f, 136f, 1080f, 2337f), page, bars))
        assertEquals(0, missingHeight(Rect(0f, 0f, 1080f, 1200f), page, bars))
    }
}
