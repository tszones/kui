package dev.kui.components.tooltip

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.kui.components.modal.rememberKuiModalTransition
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.KuiAnchor
import dev.kui.components.overlay.KuiAnchoredPlacement
import dev.kui.components.overlay.KuiAnchoredPosition
import dev.kui.components.overlay.KuiSide
import dev.kui.components.overlay.kuiAnchor
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The mouse has to rest this long on a control before its tooltip shows. */
private const val HoverDelayMillis = 500L

/** For this long after a tooltip has gone, the next one shows at once. */
private const val WarmMillis = 300L

/** Time to move the mouse from the control onto the tooltip. */
private const val LeaveMillis = 100L

/** How long a tooltip stays after the finger that held the control is lifted. */
private const val TouchMillis = 1500L

private val MaxWidth = 320.dp

/** Space around the box for the arrow, which can be on any side. */
private val ArrowHeight = 6.dp
private val ArrowWidth = 12.dp

/**
 * A short text that explains a control, such as the name of an icon button.
 *
 * ```
 * KuiTooltip("Archive") {
 *     KuiIconButton(onClick = ::archive, contentDescription = "Archive") { ... }
 * }
 * ```
 *
 * It shows when the mouse rests on the control, when the control gets the focus from the keyboard,
 * and when a finger holds it. After that the next tooltip shows without waiting, so one can run along
 * a toolbar. Leaving, a click, and Escape hide it. It never takes the focus.
 *
 * Do not put anything into it that people need: they may not find it. Screen readers read the text
 * when the tooltip shows, but an icon button still needs a name of its own. For anything that can be
 * clicked use [dev.kui.components.popover.KuiPopover].
 *
 * @param text what the tooltip says, up to 320dp wide before it wraps.
 * @param modifier applied to the box around the control.
 * @param side where the tooltip shows if there is room.
 * @param enabled when false, the tooltip does not show.
 * @param content the control. It may be disabled.
 */
@Composable
fun KuiTooltip(
    text: String,
    modifier: Modifier = Modifier,
    side: KuiSide = KuiSide.Top,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val state = remember { TooltipState(scope) }
    val currentEnabled by rememberUpdatedState(enabled)
    DisposableEffect(state) { onDispose { state.hide() } }
    LaunchedEffect(enabled) { if (!enabled) state.hide() }

    Box(
        modifier = modifier
            .kuiAnchor(state.anchor)
            .onFocusChanged {
                // A click also focuses the control, but the mouse already shows the tooltip.
                if (!it.hasFocus) state.hide() else if (currentEnabled && !state.pressed) state.show()
            }
            .onPreviewKeyEvent {
                val hides = it.key == Key.Escape && it.type == KeyEventType.KeyDown && state.open
                if (hides) state.hide()
                hides
            }
            .pointerInput(state) { watchMouse(state) { currentEnabled } }
            .pointerInput(state) { showWhileHeld(state) { currentEnabled } },
        propagateMinConstraints = true,
    ) {
        content()
        // In here, because a popup is placed next to the layout that it is in.
        TooltipPopup(state, text, side)
    }
}

/** At most one tooltip shows at a time, in all windows. */
private object Tooltips {
    private var shown: TooltipState? = null
    private var cooling: Job? = null

    /** Whether the user is looking at tooltips, so that the next one need not wait. */
    var warm = false
        private set

    fun show(state: TooltipState) {
        cooling?.cancel()
        val before = shown
        shown = state
        if (before !== state) before?.replace()
        warm = true
    }

    fun hidden(state: TooltipState, scope: CoroutineScope) {
        if (shown !== state) return
        shown = null
        cooling?.cancel()
        cooling = scope.launch {
            try {
                delay(WarmMillis)
            } finally {
                if (shown == null) warm = false
            }
        }
        // The scope is gone when the control is.
        if (cooling?.isActive != true) warm = false
    }
}

private class TooltipState(private val scope: CoroutineScope) {
    val anchor = KuiAnchor()

    var open by mutableStateOf(false)
        private set

    /** Whether it took the place of another tooltip, or the other way round. That needs no animation. */
    var instant by mutableStateOf(false)
        private set

    /** Whether the mouse or a finger is down on the control. */
    var pressed = false
    private var showing: Job? = null
    private var hiding: Job? = null

    fun show(delayMillis: Long = 0) {
        hiding?.cancel()
        if (open) return
        if (delayMillis == 0L || Tooltips.warm) return showNow()
        // Moving on over the control does not start the time again.
        if (showing?.isActive == true) return
        showing = scope.launch {
            delay(delayMillis)
            showNow()
        }
    }

    private fun showNow() {
        showing?.cancel()
        instant = Tooltips.warm
        open = true
        Tooltips.show(this)
    }

    fun hide(delayMillis: Long = 0) {
        showing?.cancel()
        hiding?.cancel()
        if (!open) return
        if (delayMillis == 0L) return hideNow()
        hiding = scope.launch {
            delay(delayMillis)
            hideNow()
        }
    }

    private fun hideNow() {
        instant = false
        open = false
        Tooltips.hidden(this, scope)
    }

    /** Another tooltip shows. */
    fun replace() {
        hiding?.cancel()
        instant = true
        open = false
    }
}

/** Enter and leave with the mouse, on the control or on the tooltip. A press is about the control, not about its name. */
private suspend fun PointerInputScope.watchMouse(state: TooltipState, enabled: () -> Boolean) = awaitPointerEventScope {
    var clicked = false
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        if (event.changes.first().type != PointerType.Mouse) continue
        when (event.type) {
            PointerEventType.Enter, PointerEventType.Move ->
                if (enabled() && !clicked && !state.pressed) state.show(HoverDelayMillis)
            PointerEventType.Press -> {
                clicked = true
                state.pressed = true
                state.hide()
            }
            PointerEventType.Release -> state.pressed = false
            PointerEventType.Exit -> {
                clicked = false
                state.hide(LeaveMillis)
            }
        }
    }
}

private suspend fun PointerInputScope.showWhileHeld(state: TooltipState, enabled: () -> Boolean) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    if (down.type == PointerType.Mouse) return@awaitEachGesture
    state.pressed = true
    try {
        withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation(PointerEventPass.Initial) }
    } catch (_: PointerEventTimeoutCancellationException) {
        if (!enabled()) return@awaitEachGesture
        state.show()
        // The control must not take this for a click.
        while (true) {
            val changes = awaitPointerEvent(PointerEventPass.Initial).changes
            changes.forEach { it.consume() }
            if (changes.all { it.changedToUpIgnoreConsumed() || !it.pressed }) break
        }
        state.hide(TouchMillis)
    } finally {
        state.pressed = false
    }
}

@Composable
private fun TooltipPopup(state: TooltipState, text: String, side: KuiSide) {
    val transition = rememberKuiModalTransition()
    if (!state.open && !transition.present) return
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val millis = if (state.instant) 0 else LocalKuiMotion.current.fastMillis
    val shape = RoundedCornerShape(LocalKuiRadius.current.md)
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val direction = LocalLayoutDirection.current
    val place = remember(state, side, density, insets, spacing) {
        TooltipPlace(state.anchor, side, density, insets, (spacing.sm - ArrowHeight).coerceAtLeast(0.dp))
    }

    Popup(
        popupPositionProvider = place,
        properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        // On Android a popup takes both from the system. An app may have set its own for the page.
        CompositionLocalProvider(LocalLayoutDirection provides direction, LocalDensity provides density) {
            transition.Run(state.open, openMillis = millis, closeMillis = millis)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = if (place.position == null) 0f else transition.progress
                        scaleX = 0.95f + 0.05f * transition.progress
                        scaleY = scaleX
                        val origin = place.position?.origin
                        if (origin != null && size.width > 0f && size.height > 0f) {
                            transformOrigin = TransformOrigin(origin.x / size.width, origin.y / size.height)
                        }
                    }
                    .drawBehind {
                        val at = place.position ?: return@drawBehind
                        drawPath(arrow(at, direction, spacing.sm.toPx()), colors.foreground)
                    }
                    .padding(ArrowHeight)
                    .pointerInput(state) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Enter -> state.show()
                                    PointerEventType.Exit -> state.hide(LeaveMillis)
                                }
                            }
                        }
                    }
                    .background(colors.foreground, shape)
                    .widthIn(max = MaxWidth)
                    .padding(horizontal = spacing.md, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            ) {
                BasicText(text, style = LocalKuiTypography.current.caption.copy(color = colors.background))
            }
        }
    }
}

/** A triangle whose tip points to the middle of the control, away from the rounded corners of the box. */
private fun DrawScope.arrow(
    at: KuiAnchoredPosition,
    direction: LayoutDirection,
    corner: Float,
): Path {
    val height = ArrowHeight.toPx()
    val half = ArrowWidth.toPx() / 2
    val isLeft = (at.side == KuiSide.Start) == (direction == LayoutDirection.Ltr)
    // One pixel into the box, so that no line shows between the two.
    return Path().apply {
        if (at.side == KuiSide.Top || at.side == KuiSide.Bottom) {
            val reach = height + corner + half
            val x = if (size.width < 2 * reach) center.x else at.origin.x.toFloat().coerceIn(reach, size.width - reach)
            val base = if (at.side == KuiSide.Top) size.height - height - 1f else height + 1f
            moveTo(x - half, base)
            lineTo(x, if (at.side == KuiSide.Top) size.height else 0f)
            lineTo(x + half, base)
        } else {
            val base = if (isLeft) size.width - height - 1f else height + 1f
            val y = at.origin.y.toFloat().coerceIn(minOf(height + half, center.y), maxOf(size.height - height - half, center.y))
            moveTo(base, y - half)
            lineTo(if (isLeft) size.width else 0f, y)
            lineTo(base, y + half)
        }
        close()
    }
}

/** The same rules as for popovers, for a popup that is only as large as the tooltip. */
private class TooltipPlace(
    private val anchor: KuiAnchor,
    private val side: KuiSide,
    private val density: Density,
    private val insets: WindowInsets,
    private val margin: Dp,
) : PopupPositionProvider {
    var position: KuiAnchoredPosition? by mutableStateOf(null)
        private set

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        // On Android `windowSize` leaves out the system bars, and the bounds do not.
        val window = anchor.coordinates?.takeIf { it.isAttached }?.findRootCoordinates()?.size ?: windowSize
        val space = with(density) { margin.roundToPx() }
        val left = insets.getLeft(density, layoutDirection) + space
        val top = insets.getTop(density) + space
        val found = KuiAnchoredPlacement(
            anchor = anchorBounds,
            area = IntRect(
                left = left,
                top = top,
                right = (window.width - insets.getRight(density, layoutDirection) - space).coerceAtLeast(left),
                bottom = (window.height - insets.getBottom(density) - space).coerceAtLeast(top),
            ),
            side = side,
            align = KuiAlign.Center,
            gap = 0,
            layoutDirection = layoutDirection,
        ).position(popupContentSize)
        position = found
        return found.offset
    }
}

// Trial.
