package dev.kui.components.collapsible

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import dev.kui.theme.LocalKuiMotion
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shows or hides [content] by changing its height. Any button can control it:
 *
 * ```
 * Column {
 *     KuiButton({ open = !open }, Modifier.kuiExpands(open) { open = it }) { KuiButtonText("Details") }
 *     KuiCollapsible(open) { ... }
 * }
 * ```
 *
 * The height follows the content: when the content grows or shrinks on the way, or [open] changes
 * again, the movement goes on from where it is.
 *
 * While it is closed, the content is not there for the keyboard and for accessibility services. What
 * it keeps with `rememberSaveable` comes back when it opens again.
 *
 * For several sections with titles, use a `KuiAccordion`.
 *
 * @param open whether the content is shown.
 * @param modifier applied to the box around the content. That box stays when it is closed, with a
 *   height of 0, so put padding on the content.
 */
@Composable
fun KuiCollapsible(
    open: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember { CollapsibleState(open) }
    val holder = rememberSaveableStateHolder()
    // In the same frame, so that nothing has to wait for the content.
    if (open) state.present = true
    LaunchedEffect(open) {
        if (!open) snapshotFlow { state.shown }.collect { if (it == 0) state.present = false }
    }

    Box(modifier.clipToBounds() then CollapsibleElement(state, open, LocalKuiMotion.current.baseMillis)) {
        if (open || state.present) holder.SaveableStateProvider("content", content)
    }
}

/**
 * Tells screen readers that a control shows and hides something on this page, and whether that is
 * shown. Put it on the button that controls a [KuiCollapsible]; a click does the same as without it.
 */
fun Modifier.kuiExpands(open: Boolean, onOpenChange: (Boolean) -> Unit): Modifier = semantics {
    if (open) {
        collapse { onOpenChange(false); true }
    } else {
        expand { onOpenChange(true); true }
    }
}

private class CollapsibleState(open: Boolean) {
    /** Whether the content is composed. */
    var present by mutableStateOf(open)

    /** Height on the screen, in pixels. Null until it has been measured, when it opens without a movement. */
    var shown by mutableStateOf(if (open) null else 0)
}

private data class CollapsibleElement(
    val state: CollapsibleState,
    val open: Boolean,
    val durationMillis: Int,
) : ModifierNodeElement<CollapsibleNode>() {
    override fun create() = CollapsibleNode(state, open, durationMillis)

    override fun update(node: CollapsibleNode) {
        node.state = state
        node.open = open
        node.durationMillis = durationMillis
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "kuiCollapsible"
        properties["open"] = open
    }
}

private class CollapsibleNode(var state: CollapsibleState, var open: Boolean, var durationMillis: Int) :
    Modifier.Node(),
    LayoutModifierNode {

    private var measuredOpen = open
    private var target = 0
    private var from = 0

    private val progress = Animatable(1f)
    private var movement: Job? = null
    private var moving = false

    /** From the frame that starts a movement until its animation runs. */
    private var starting = false

    /** Height of the content when the parent asked for it before measuring, as with `IntrinsicSize`. */
    private var asked = 0

    override fun onDetach() {
        moving = false
        starting = false
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        // A parent that asked got the height of this moment, and must not keep the content to that.
        val content = measurable.measure(constraints.copy(minHeight = 0, maxHeight = maxOf(constraints.maxHeight, asked)))
        if (isLookingAhead) return layout(content.width, if (open) content.height else 0) { content.place(0, 0) }
        val previous = target
        target = if (open) content.height else 0
        val before = Snapshot.withoutReadObservation { state.shown }
        when {
            before == null || durationMillis == 0 -> stop()
            open != measuredOpen -> moveFrom(before)
            // Without a movement, the box is as high as its content at once.
            moving && target != previous -> moveFrom(before)
        }
        measuredOpen = open

        // Read in any case, so that a new movement measures this again.
        val height = heightNow(target)
        state.shown = height
        return layout(content.width, height) { content.place(0, 0) }
    }

    // Without these, asking for a size would count as a layout and could start a movement.
    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) =
        measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) =
        measurable.maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) =
        heightFor(measurable.minIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) =
        heightFor(measurable.maxIntrinsicHeight(width))

    private fun heightFor(content: Int): Int {
        asked = content
        val before = state.shown
        // The next measurement starts the movement.
        if (open != measuredOpen && durationMillis != 0 && before != null) return before
        return heightNow(if (open) content else 0)
    }

    private fun heightNow(target: Int): Int {
        val done = progress.value
        return if (moving) from + ((target - from) * if (starting) 0f else done).roundToInt() else target
    }

    private fun moveFrom(height: Int) {
        from = height
        starting = true
        moving = true
        movement?.cancel()
        movement = coroutineScope.launch {
            progress.snapTo(0f)
            starting = false
            progress.animateTo(1f, tween(durationMillis))
            moving = false
        }
    }

    private fun stop() {
        movement?.cancel()
        moving = false
        starting = false
    }
}
