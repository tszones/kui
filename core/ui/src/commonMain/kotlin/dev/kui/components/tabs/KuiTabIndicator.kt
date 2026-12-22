package dev.kui.components.tabs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** One tab, as its bar sees it. */
internal class KuiTabHandle {
    var selected by mutableStateOf(false)

    /** Where it is in the scrolling content of the bar. Null until it has been placed. */
    var bounds by mutableStateOf<Rect?>(null)
}

/** What a [KuiTabs] knows about its tabs. */
internal class KuiTabsState {
    val tabs = mutableStateListOf<KuiTabHandle>()

    /** The scrolling content of the bar. */
    var coordinates: LayoutCoordinates? = null

    val selected: KuiTabHandle? get() = tabs.firstOrNull { it.selected }
}

/**
 * Draws what marks the selected tab, behind the tabs, and slides it when another one is selected.
 *
 * The slide starts from where the mark is on the screen, and ends at where the tab is now. Another
 * click on the way, or a label that changes its width, therefore never makes it jump.
 *
 * @param position see [KuiTabs].
 */
internal fun Modifier.kuiTabIndicator(
    state: KuiTabsState,
    position: (() -> Float)?,
    durationMillis: Int,
    draw: DrawScope.(Rect) -> Unit,
): Modifier = this then TabIndicatorElement(state, position, durationMillis, draw)

private data class TabIndicatorElement(
    val state: KuiTabsState,
    val position: (() -> Float)?,
    val durationMillis: Int,
    val drawIndicator: DrawScope.(Rect) -> Unit,
) : ModifierNodeElement<TabIndicatorNode>() {
    override fun create() = TabIndicatorNode(state, position, durationMillis, drawIndicator)

    override fun update(node: TabIndicatorNode) {
        node.state = state
        node.position = position
        node.durationMillis = durationMillis
        node.drawIndicator = drawIndicator
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "kuiTabIndicator"
    }
}

private class TabIndicatorNode(
    var state: KuiTabsState,
    var position: (() -> Float)?,
    var durationMillis: Int,
    var drawIndicator: DrawScope.(Rect) -> Unit,
) : Modifier.Node(), DrawModifierNode {

    /** Where it was drawn last. */
    private var shown: Rect? = null

    private var lastTab: KuiTabHandle? = null
    private var lastPosition = Float.NaN

    private var from = Rect.Zero
    private val progress = Animatable(1f)
    private var slide: Job? = null
    private var sliding = false

    /** From the frame that starts a slide until its animation runs. */
    private var starting = false

    override fun onReset() = forget()

    override fun onDetach() = forget()

    private fun forget() {
        shown = null
        lastTab = null
        lastPosition = Float.NaN
        stop()
    }

    override fun ContentDrawScope.draw() {
        val position = position
        val jumped: Boolean
        val target: Rect?
        if (position == null) {
            val tab = state.selected
            target = tab?.bounds
            jumped = tab !== lastTab
            lastTab = tab
            lastPosition = Float.NaN
        } else {
            val at = position()
            target = boundsAt(at)
            // A pager that is told to go far skips the pages in between, all in one frame.
            jumped = abs(at - lastPosition) >= 1f
            lastPosition = at
            lastTab = null
        }

        val start = shown
        if (target == null) {
            shown = null
        } else {
            if (jumped) {
                if (start == null || durationMillis == 0) stop() else slideFrom(start)
            }
            // Read in any case, so that a new slide draws this again.
            val done = progress.value
            val bounds = if (sliding) lerp(from, target, if (starting) 0f else done) else target
            shown = bounds
            drawIndicator(bounds)
        }
        drawContent()
    }

    private fun DrawScope.boundsAt(position: Float): Rect? {
        val bounds = state.tabs.mapNotNull { it.bounds }.sortedBy { it.left }
        if (bounds.isEmpty() || position.isNaN()) return null
        val ordered = if (layoutDirection == LayoutDirection.Rtl) bounds.asReversed() else bounds
        val at = position.coerceIn(0f, ordered.lastIndex.toFloat())
        val before = at.toInt()
        return lerp(ordered[before], ordered[minOf(before + 1, ordered.lastIndex)], at - before)
    }

    private fun slideFrom(start: Rect) {
        from = start
        starting = true
        sliding = true
        slide?.cancel()
        slide = coroutineScope.launch {
            progress.snapTo(0f)
            starting = false
            progress.animateTo(1f, tween(durationMillis))
            sliding = false
        }
    }

    private fun stop() {
        slide?.cancel()
        sliding = false
        starting = false
    }
}
