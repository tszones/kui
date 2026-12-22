package dev.kui.components.contextmenu

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.menu.KuiMenu
import dev.kui.components.menu.KuiMenuItemPadding
import dev.kui.components.menu.KuiMenuPadding
import dev.kui.components.menu.KuiMenuRows
import dev.kui.components.menu.openAndFollow
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.KuiSide
import dev.kui.components.overlay.kuiAnchor
import dev.kui.theme.KuiLongPressState
import dev.kui.theme.kuiLongPressParent

/**
 * A menu of actions for what it is around: a file, a row of a table, a canvas.
 *
 * ```
 * KuiContextMenu(
 *     items = {
 *         KuiMenuItem("Rename", onClick = ::rename, shortcut = "F2")
 *         KuiMenuItem("Delete", onClick = ::delete, destructive = true)
 *     },
 * ) {
 *     FileRow(file)
 * }
 * ```
 *
 * It opens where the right mouse button is pressed or a finger is held. With the focus inside, the
 * menu key and Shift+F10 open it below [content].
 *
 * Text fields inside keep the right button and the held finger for their own menu, with cut, copy,
 * and paste. Of two context menus inside each other, the inner one opens.
 *
 * Nothing on the screen tells that the menu is there, so offer its actions somewhere else too.
 *
 * @param items the same items as in a [dev.kui.components.dropdownmenu.KuiDropdownMenuContent],
 *   such as [dev.kui.components.menu.KuiMenuItem].
 * @param modifier applied to the box around [content].
 * @param enabled when false, the menu does not open.
 * @param menuModifier applied to the card with the items, not to submenus. `Modifier.width` sets a fixed width.
 * @param contentPadding space between the border and the items, here and in submenus.
 * @param itemPadding space in each item around its icon and text, here and in submenus.
 * @param scrollState pass your own to draw a scroll bar with [menuModifier], or to scroll from code.
 * @param content what the menu belongs to.
 */
@Composable
fun KuiContextMenu(
    items: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    menuModifier: Modifier = Modifier,
    contentPadding: PaddingValues = KuiMenuPadding,
    itemPadding: PaddingValues = KuiMenuItemPadding,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val currentEnabled by rememberUpdatedState(enabled)
    val menu = remember { KuiMenu { open = it } }
    val haptics = LocalHapticFeedback.current
    val longPress = remember { KuiLongPressState() }

    fun openAt(point: Offset?, keyboard: Boolean = false) {
        menu.anchor.point = point
        menu.openedByKeyboard = keyboard
        menu.open()
    }

    Box(
        modifier = modifier
            .kuiAnchor(menu.anchor)
            .onKeyEvent {
                val opens = currentEnabled && it.opensMenu
                if (opens && it.type == KeyEventType.KeyDown) openAt(null, keyboard = true)
                opens
            }
            .pointerInput(menu) {
                openByRightPress(menu, { currentEnabled }) { openAt(it) }
            }
            .then(if (enabled) Modifier.kuiLongPressParent(longPress) else Modifier)
            .pointerInput(menu, haptics) {
                openWhileHeld({ currentEnabled && !longPress.isTaken }) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    openAt(it)
                }
            }
            .then(if (enabled) Modifier.semantics { onLongClick { openAt(null); true } } else Modifier),
        propagateMinConstraints = true,
    ) {
        content()

        // In here, because the layer is a child of the layout that it is in, and a row would leave space for it.
        val atPoint = menu.anchor.point != null
        KuiMenuRows(
            menu = menu,
            open = open,
            modifier = menuModifier,
            // Beside the mouse, so that it is on no item when the menu had to move up.
            side = if (atPoint) KuiSide.End else KuiSide.Bottom,
            align = KuiAlign.Start,
            gap = 2.dp,
            movesTo = { openAt(it) },
            contentPadding = contentPadding,
            itemPadding = itemPadding,
            scrollState = scrollState,
            content = items,
        )
    }
}

/** `VK_CONTEXT_MENU` of AWT. Compose for desktop has no name for it. The lower half of a key is its native code. */
private const val DesktopMenuKey = 525L

private val KeyEvent.opensMenu: Boolean
    get() = key == Key.Menu || (key.keyCode and 0xFFFFFFFF) == DesktopMenuKey || (key == Key.F10 && isShiftPressed)

/** Also what is inside the box may want the right button, as a text field does. It then takes the press. */
private suspend fun PointerInputScope.openByRightPress(
    menu: KuiMenu,
    enabled: () -> Boolean,
    onOpen: (Offset) -> Unit,
) = awaitPointerEventScope {
    while (true) {
        // Not awaitFirstDown, which only knows the left button of a mouse.
        val event = awaitPointerEvent()
        val down = event.changes.first()
        if (event.type != PointerEventType.Press || down.type != PointerType.Mouse) continue
        if (down.isConsumed || !event.buttons.isSecondaryPressed || event.buttons.isPrimaryPressed || !enabled()) continue
        down.consume()
        openAndFollow(menu, down) { onOpen(down.position) }
    }
}

private suspend fun PointerInputScope.openWhileHeld(enabled: () -> Boolean, onOpen: (Offset) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    if (down.type == PointerType.Mouse) return@awaitEachGesture
    try {
        withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation(PointerEventPass.Initial) }
    } catch (_: PointerEventTimeoutCancellationException) {
        if (!enabled()) return@awaitEachGesture
        onOpen(down.position)
        // What is under the finger must not take this for a click.
        while (true) {
            val changes = awaitPointerEvent(PointerEventPass.Initial).changes
            changes.forEach { it.consume() }
            if (changes.all { it.changedToUpIgnoreConsumed() || !it.pressed }) break
        }
    }
}
