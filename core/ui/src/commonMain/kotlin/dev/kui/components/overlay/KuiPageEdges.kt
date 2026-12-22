package dev.kui.components.overlay

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Wider than any system bar. If the page is further away from the edge, something else of the app is there. */
private val WidestBar = 64.dp

/**
 * Where the system bars are, as far as the page can tell.
 *
 * Up to Android 10, a popup that covers the screen gets no insets, although status and navigation bar
 * cover it. The page knows better: either it has insets itself, or it begins and ends at the bars.
 *
 * @param insets those of the page, not of the popup.
 */
internal class KuiPageEdges(private val insets: WindowInsets) {
    /** Something on the page, to find its root. */
    val page = KuiAnchor()

    /** How much of each edge of [layer] is covered. [size] is that of the layer. */
    fun Density.coveredOf(layer: KuiAnchor, size: IntSize, direction: LayoutDirection): IntRect {
        val root = page.coordinates?.takeIf { it.isAttached }?.findRootCoordinates() ?: return IntRect.Zero
        val corner = layer.coordinates?.takeIf { it.isAttached }?.positionOnScreen()
        val at: Offset = if (corner == null) root.positionInWindow() else root.positionOnScreen() - corner

        fun bar(distance: Float, inset: Int) =
            (distance.roundToInt() + inset).takeIf { it in 0..WidestBar.roundToPx() } ?: 0

        return IntRect(
            left = bar(at.x, insets.getLeft(this, direction)),
            top = bar(at.y, insets.getTop(this)),
            right = bar(size.width - at.x - root.size.width, insets.getRight(this, direction)),
            bottom = bar(size.height - at.y - root.size.height, insets.getBottom(this)),
        )
    }
}

internal val LocalKuiPageEdges = staticCompositionLocalOf<KuiPageEdges?> { null }
