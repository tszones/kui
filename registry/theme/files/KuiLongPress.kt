package dev.kui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.traverseAncestors
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize

private object LongPressKey

/** Tells a parent that opens something on a long press whether the finger is on a child that needs the press itself. */
internal class KuiLongPressState {
    var isTaken = false
        internal set
}

/**
 * Keeps a long press for what is inside, for example to select text. A context menu around it then
 * does not open. The text fields of Kui have it already.
 */
fun Modifier.kuiKeepsLongPress(): Modifier = this then LongPressElement(null)

/** Fills in [state] when a finger goes down, before the `Main` pass reaches this modifier. */
internal fun Modifier.kuiLongPressParent(state: KuiLongPressState): Modifier = this then LongPressElement(state)

private data class LongPressElement(val state: KuiLongPressState?) : ModifierNodeElement<LongPressNode>() {
    override fun create() = LongPressNode(state)

    override fun update(node: LongPressNode) {
        node.state = state
    }

    override fun InspectorInfo.inspectableProperties() {
        name = if (state == null) "kuiKeepsLongPress" else "kuiLongPressParent"
    }
}

private class LongPressNode(var state: KuiLongPressState?) : Modifier.Node(), PointerInputModifierNode, TraversableNode {
    override val traverseKey: Any get() = LongPressKey

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pointerEvent.changes.none { it.changedToDownIgnoreConsumed() }) return
        when (pass) {
            // From the outside in.
            PointerEventPass.Initial -> state?.isTaken = false
            // From the inside out. A parent with a menu takes the press from the menus around it, too.
            PointerEventPass.Main -> traverseAncestors(LongPressKey) {
                (it as LongPressNode).state?.isTaken = true
                true
            }
            PointerEventPass.Final -> Unit
        }
    }

    override fun onCancelPointerInput() = Unit
}
