package dev.kui.components.modal

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt

/** Wider than any system bar. If the page is further away from the edge, something else of the app is there. */
private val WidestBar = 64.dp

/**
 * The system bars over a [KuiModalLayer], as far as the page can tell.
 *
 * Up to Android 10, a popup that covers the screen gets no insets, although the bars cover it. The
 * page knows better: either it has insets itself, or it begins and ends at the bars.
 *
 * @param insets those of the page, not of the popup.
 */
internal class KuiModalBars(private val insets: WindowInsets) : WindowInsets {
    private var page by mutableStateOf<Rect?>(null)
    private var layer by mutableStateOf<Rect?>(null)

    fun placePage(coordinates: LayoutCoordinates) {
        page = coordinates.findRootCoordinates().onScreen()
    }

    fun placeLayer(coordinates: LayoutCoordinates) {
        layer = coordinates.onScreen()
    }

    override fun getLeft(density: Density, layoutDirection: LayoutDirection) =
        density.bar(insets.getLeft(density, layoutDirection)) { page, layer -> page.left - layer.left }

    override fun getTop(density: Density) =
        density.bar(insets.getTop(density)) { page, layer -> page.top - layer.top }

    override fun getRight(density: Density, layoutDirection: LayoutDirection) =
        density.bar(insets.getRight(density, layoutDirection)) { page, layer -> layer.right - page.right }

    override fun getBottom(density: Density) =
        density.bar(insets.getBottom(density)) { page, layer -> layer.bottom - page.bottom }

    private fun Density.bar(inset: Int, distance: (page: Rect, layer: Rect) -> Float): Int {
        val covered = distance(page ?: return 0, layer ?: return 0).roundToInt() + inset
        return if (covered in 0..WidestBar.roundToPx()) covered else 0
    }

    private fun LayoutCoordinates.onScreen(): Rect? =
        positionOnScreen().takeIf { it.isSpecified }?.let { Rect(it, size.toSize()) }
}

/** Those of the outermost layer, for a layer that is opened from another one. */
internal val LocalKuiModalBars = staticCompositionLocalOf<KuiModalBars?> { null }

/** What a panel in a [KuiModalLayer] keeps clear of. Elsewhere the same as `WindowInsets.safeDrawing`. */
@Composable
internal fun kuiModalInsets(): WindowInsets {
    val own = WindowInsets.safeDrawing
    val bars = LocalKuiModalBars.current ?: return own
    return remember(own, bars) { own.union(bars) }
}
