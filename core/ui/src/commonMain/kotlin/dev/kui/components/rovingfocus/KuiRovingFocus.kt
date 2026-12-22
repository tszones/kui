package dev.kui.components.rovingfocus

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusPropertiesModifierNode
import androidx.compose.ui.focus.FocusRequesterModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyInputModifierNode
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.TraversableNode.Companion.TraverseDescendantsAction
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.requireLayoutDirection
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

/** The arrow keys that move the focus in a [kuiRovingFocusGroup]. */
internal enum class KuiRovingKeys(val horizontal: Boolean, val vertical: Boolean) {
    LeftRight(true, false),
    UpDown(false, true),
    All(true, true),
}

/**
 * Makes the controls inside one stop for the Tab key, like a tab list or a toolbar on the web.
 *
 * Tab enters at the selected control, or at the first one when none is selected, and the next Tab
 * leaves. Inside, the arrow keys move to the next and previous control and go round at the ends;
 * Home and Page Up go to the first, End and Page Down to the last. Disabled controls are skipped.
 *
 * The order is the one in which the controls are laid out, so it is right in right-to-left layouts
 * and when they wrap to a second line. Each control needs a [kuiRovingFocusItem].
 *
 * @param keys the arrow keys that move. The others are left to what is around the group.
 * @param oneStop when false, Tab stops at every control, and Page Up and Page Down scroll the page
 *   as usual. The headers of an accordion do that.
 */
internal fun Modifier.kuiRovingFocusGroup(keys: KuiRovingKeys, oneStop: Boolean = true): Modifier =
    this then RovingGroupElement(keys, oneStop)

/**
 * One control in a [kuiRovingFocusGroup]. Put it before the `clickable`, `selectable`, or
 * `toggleable` of the control.
 *
 * @param selected whether Tab should enter the group here.
 * @param enabled the same as for the control.
 * @param onArrow called after a key has moved the focus here, but not for Tab or a click.
 */
internal fun Modifier.kuiRovingFocusItem(selected: Boolean, enabled: Boolean, onArrow: () -> Unit = {}): Modifier =
    this then RovingItemElement(selected, enabled, onArrow)

private object RovingFocusKey

private data class RovingGroupElement(
    val keys: KuiRovingKeys,
    val oneStop: Boolean,
) : ModifierNodeElement<RovingGroupNode>() {
    override fun create() = RovingGroupNode(keys, oneStop)

    override fun update(node: RovingGroupNode) {
        node.keys = keys
        node.oneStop = oneStop
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "kuiRovingFocusGroup"
        properties["keys"] = keys
        properties["oneStop"] = oneStop
    }
}

private class RovingGroupNode(var keys: KuiRovingKeys, var oneStop: Boolean) :
    Modifier.Node(),
    KeyInputModifierNode,
    TraversableNode {

    override val traverseKey: Any get() = RovingFocusKey

    /** The control that has the focus, or is about to get it. */
    var current: RovingItemNode? = null

    private fun items(): List<RovingItemNode> = buildList {
        traverseDescendants(RovingFocusKey) {
            if (it is RovingItemNode) {
                if (it.enabled) add(it)
                TraverseDescendantsAction.ContinueTraversal
            } else {
                // A group in a group has its own keys.
                TraverseDescendantsAction.SkipSubtreeAndContinueTraversal
            }
        }
    }

    /** The only control that Tab can reach. */
    fun stop(): RovingItemNode? {
        current?.takeIf { it.isAttached && it.enabled }?.let { return it }
        val items = items()
        return items.firstOrNull { it.selected } ?: items.firstOrNull()
    }

    override fun onPreKeyEvent(event: KeyEvent) = false

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed || event.isShiftPressed) return false
        val rtl = requireLayoutDirection() == LayoutDirection.Rtl
        val move: (at: Int, count: Int) -> Int = when (event.key) {
            Key.DirectionRight -> if (!keys.horizontal) return false else if (rtl) ::previous else ::next
            Key.DirectionLeft -> if (!keys.horizontal) return false else if (rtl) ::next else ::previous
            Key.DirectionDown -> if (keys.vertical) ::next else return false
            Key.DirectionUp -> if (keys.vertical) ::previous else return false
            Key.MoveHome -> ::first
            Key.MoveEnd -> ::last
            Key.PageUp -> if (oneStop) ::first else return false
            Key.PageDown -> if (oneStop) ::last else return false
            else -> return false
        }
        val items = items()
        val from = current ?: return false
        val at = items.indexOf(from)
        if (at < 0) return false
        val target = items[move(at, items.size)]
        if (target !== from) {
            current = target
            if (target.requestFocus()) target.onArrow() else current = from
        }
        return true
    }

    private fun next(at: Int, count: Int) = (at + 1) % count

    private fun previous(at: Int, count: Int) = (at + count - 1) % count

    @Suppress("UNUSED_PARAMETER")
    private fun first(at: Int, count: Int) = 0

    @Suppress("UNUSED_PARAMETER")
    private fun last(at: Int, count: Int) = count - 1
}

private data class RovingItemElement(
    val selected: Boolean,
    val enabled: Boolean,
    val onArrow: () -> Unit,
) : ModifierNodeElement<RovingItemNode>() {
    override fun create() = RovingItemNode(selected, enabled, onArrow)

    override fun update(node: RovingItemNode) {
        node.selected = selected
        node.enabled = enabled
        node.onArrow = onArrow
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "kuiRovingFocusItem"
        properties["selected"] = selected
        properties["enabled"] = enabled
    }
}

private class RovingItemNode(var selected: Boolean, var enabled: Boolean, var onArrow: () -> Unit) :
    Modifier.Node(),
    TraversableNode,
    FocusPropertiesModifierNode,
    FocusEventModifierNode,
    FocusRequesterModifierNode,
    PointerInputModifierNode {

    override val traverseKey: Any get() = RovingFocusKey

    private var pressed = false

    private fun group(): RovingGroupNode? = if (isAttached) findNearestAncestor(RovingFocusKey) as? RovingGroupNode else null

    override fun applyFocusProperties(focusProperties: FocusProperties) {
        val group = group() ?: return
        if (group.oneStop && !pressed && group.stop() !== this) focusProperties.canFocus = false
    }

    override fun onFocusEvent(focusState: FocusState) {
        val group = group() ?: return
        if (focusState.hasFocus) {
            group.current = this
        } else if (group.current === this) {
            group.current = null
        }
    }

    override fun onDetach() {
        pressed = false
    }

    /** A control asks for the focus when it is pressed with a mouse, also when Tab cannot reach it. */
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass == PointerEventPass.Initial) pressed = pointerEvent.changes.any { it.pressed }
    }

    override fun onCancelPointerInput() {
        pressed = false
    }
}
