package dev.kui.components.dialog

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import kotlin.math.abs

/** Dims the page in both appearances. A palette color would lighten a dark page or tint a light one. */
private val ScrimColor = Color.Black.copy(alpha = 0.5f)

private val MaxWidth = 512.dp

/** Below this height [KuiDialogContent] stops shrinking and the whole dialog scrolls instead. */
private val MinContentHeight = 96.dp

/** Room for the focus ring of a checkbox or switch at the edge of the scrolling area. */
private val FocusRingSpace = 4.dp

/**
 * Modal dialog in the middle of the window, over a scrim.
 *
 * The caller owns [open]. Escape, the system back action, and a click on the scrim only call
 * [onDismissRequest]; set [open] to `false` there to close the dialog. Keep calling [KuiDialog]
 * with `open = false` instead of leaving it out, otherwise it disappears without its animation.
 * The content is still shown while the dialog fades out, so do not clear the data it reads in the
 * same step.
 *
 * ```
 * var open by remember { mutableStateOf(false) }
 * KuiDialog(open = open, onDismissRequest = { open = false }) {
 *     KuiDialogHeader {
 *         KuiDialogTitle("Rename project")
 *         KuiDialogDescription("Links to the old name keep working.")
 *     }
 *     KuiDialogContent { ... }
 *     KuiDialogFooter { ... }
 * }
 * ```
 *
 * Focus moves to the dialog itself, so the keyboard of a phone stays closed and the first Tab goes
 * to the first control. To start in a field, request focus for it in a `LaunchedEffect` inside
 * [content]. Tab stays inside, and closing returns focus to the control that had it.
 *
 * The dialog is at most 512dp wide and keeps a margin to the edges of the window, the system bars,
 * and the software keyboard. When it is too tall, [KuiDialogContent] scrolls between the header and
 * the footer.
 *
 * It is built on [Popup], not on `Dialog`: from common code, `Dialog` cannot change the color of
 * its scrim or turn off its own animation. Like any [Popup] it counts as one empty child of the
 * layout it is called in. In a `Row` or `Column` with spacing, put it in a `Box` with its button.
 *
 * @param open whether the dialog is shown.
 * @param onDismissRequest called when the user asks to close the dialog.
 * @param modifier applied to the dialog box. `Modifier.width` replaces the default width.
 * @param dismissOnBackPress whether Escape and the system back action call [onDismissRequest].
 *   When `false` they do nothing.
 * @param dismissOnClickOutside whether a click on the scrim calls [onDismissRequest].
 * @param content header, content, and footer, stacked.
 */
@Composable
fun KuiDialog(
    open: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val present by remember { derivedStateOf { progress.value > 0f } }
    val motion = LocalKuiMotion.current
    val dismiss by rememberUpdatedState(onDismissRequest)
    var hideKeyboard by remember { mutableStateOf<(() -> Unit)?>(null) }

    val back = {
        val hide = hideKeyboard
        if (hide != null) hide() else if (open && dismissOnBackPress) dismiss()
    }

    // Always emitted, so that opening does not add a child to the caller's layout.
    Box {
        if (open || present) {
            Popup(
                popupPositionProvider = WindowOrigin,
                onDismissRequest = back,
                // Back always goes to the popup, which ignores it when it should. Without this,
                // Android could pass it on and leave the screen. The scrim handles clicks outside.
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false,
                    clippingEnabled = false,
                ),
            ) {
                // On Android a popup gets back before the keyboard does. Back closes the keyboard first.
                val keyboard = LocalSoftwareKeyboardController.current
                val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                SideEffect { hideKeyboard = if (keyboardVisible && keyboard != null) keyboard::hide else null }

                LaunchedEffect(open, motion) {
                    val target = if (open) 1f else 0f
                    val millis = if (open) motion.baseMillis else motion.fastMillis
                    if (millis == 0) {
                        progress.snapTo(target)
                    } else {
                        // Setting up the window can hold up its first frames. Counting them would skip the fade.
                        if (open && !present) repeat(2) { withFrameNanos {} }
                        progress.animateTo(target, tween(millis))
                    }
                }
                val currentBack by rememberUpdatedState(back)
                val gestures = WindowInsets.systemGestures
                val direction = LocalLayoutDirection.current
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(gestures, direction) {
                            detectEdgeSwipe(
                                left = { gestures.getLeft(this, direction) },
                                right = { gestures.getRight(this, direction) },
                                onSwipe = { currentBack() },
                            )
                        }
                        // A closing dialog takes no more input, so a double click cannot submit twice.
                        .onPreviewKeyEvent { !open }
                        .pointerInput(open) {
                            if (open) return@pointerInput
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                }
                            }
                        },
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(dismissOnClickOutside) {
                                if (dismissOnClickOutside) detectClick { dismiss() }
                            }
                            .drawBehind {
                                // On iOS the popup ends at the safe area; the scrim does not.
                                drawRect(
                                    color = ScrimColor,
                                    topLeft = Offset(-size.width, -size.height),
                                    size = size * 3f,
                                    alpha = progress.value,
                                )
                            },
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = progress.value
                                scaleX = 0.95f + 0.05f * progress.value
                                scaleY = scaleX
                            }
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(LocalKuiSpacing.current.lg),
                        contentAlignment = Alignment.Center,
                    ) {
                        DialogBox(modifier, content)
                    }
                }
            }
        }
    }
}

/** Unlike `detectTapGestures`, ignores a press that moves: a swipe over the scrim is not a click. */
private suspend fun PointerInputScope.detectClick(onClick: () -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        if (change.isConsumed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
        if (change.changedToUp()) {
            change.consume()
            onClick()
            break
        }
    }
}

/**
 * Compose asks Android to keep the back gesture away from popups, and Android grants that for the
 * lowest 200dp of each edge. A swipe there arrives as touch input instead, and is back all the same.
 */
private suspend fun PointerInputScope.detectEdgeSwipe(left: () -> Int, right: () -> Int, onSwipe: () -> Unit) =
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val inward = when {
            down.type != PointerType.Touch -> 0
            down.position.x < left() -> 1
            down.position.x > size.width - right() -> -1
            else -> 0
        }
        while (inward != 0) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (change.isConsumed) break
            if (change.changedToUp()) {
                val moved = change.position - down.position
                if (moved.x * inward > 3 * viewConfiguration.touchSlop && abs(moved.y) < abs(moved.x)) onSwipe()
                break
            }
        }
    }

@Composable
private fun DialogBox(modifier: Modifier, content: @Composable () -> Unit) {
    val colors = LocalKuiColors.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    val labels = remember { DialogLabels() }
    val focusRequester = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    // The box takes the first focus and then leaves the Tab order.
    var focusable by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (!hasFocus) focusRequester.requestFocus()
    }

    KuiSurface(
        modifier = modifier
            .widthIn(max = MaxWidth)
            .fillMaxWidth()
            .dropShadow(shape, Shadow(radius = 15.dp, spread = (-3).dp, offset = DpOffset(0.dp, 10.dp), alpha = 0.1f))
            .dropShadow(shape, Shadow(radius = 6.dp, spread = (-4).dp, offset = DpOffset(0.dp, 4.dp), alpha = 0.1f))
            .semantics {
                dialog()
                labels.title?.let { paneTitle = it }
                val description = listOfNotNull(labels.title, labels.description).joinToString("\n")
                if (description.isNotEmpty()) contentDescription = description
            }
            .focusRequester(focusRequester)
            .onFocusChanged {
                hasFocus = it.hasFocus
                if (it.hasFocus && !it.isFocused) focusable = false
            }
            .focusProperties { canFocus = focusable }
            .focusable()
            // Keeps clicks on the box from reaching the scrim behind it.
            .pointerInput(Unit) {},
        color = colors.card,
        border = BorderStroke(1.dp, colors.border),
        shape = shape,
    ) {
        CompositionLocalProvider(LocalDialogLabels provides labels) {
            BoxWithConstraints {
                DialogColumn(viewportHeight = constraints.maxHeight, content = content)
            }
        }
    }
}

/**
 * Stacks the parts and gives [KuiDialogContent] the height the others leave. If that is less than
 * [MinContentHeight], as on a phone on its side, everything scrolls together.
 */
@Composable
private fun DialogColumn(viewportHeight: Int, content: @Composable () -> Unit) {
    val spacing = LocalKuiSpacing.current
    Layout(
        content = content,
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(spacing.xl),
    ) { measurables, constraints ->
        val available = (viewportHeight - 2 * spacing.xl.roundToPx()).coerceAtLeast(0)
        val part = Constraints(maxWidth = constraints.maxWidth, maxHeight = available)
        val gaps = IntArray(measurables.size) { index ->
            val touchesContent = measurables[index].layoutId == ContentPart ||
                measurables.getOrNull(index - 1)?.layoutId == ContentPart
            when {
                index == 0 -> 0
                touchesContent -> (spacing.lg - FocusRingSpace).coerceAtLeast(0.dp).roundToPx()
                else -> spacing.lg.roundToPx()
            }
        }
        val fixed = measurables.map { if (it.layoutId == ContentPart) null else it.measure(part) }
        val left = available - gaps.sum() - fixed.sumOf { it?.height ?: 0 }
        val placeables = fixed.mapIndexed { index, placeable ->
            placeable ?: measurables[index].measure(
                part.copy(maxHeight = left.coerceAtLeast(MinContentHeight.roundToPx())),
            )
        }
        layout(constraints.maxWidth, constraints.constrainHeight(gaps.sum() + placeables.sumOf { it.height })) {
            var y = 0
            placeables.forEachIndexed { index, placeable ->
                y += gaps[index]
                placeable.placeRelative(0, y)
                y += placeable.height
            }
        }
    }
}

/** Groups the title and description at the top of a [KuiDialog]. */
@Composable
fun KuiDialogHeader(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spacing = LocalKuiSpacing.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        content()
    }
}

/** Dialog heading using the title typography token. Also the accessible name of the [KuiDialog]. */
@Composable
fun KuiDialogTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.cardForeground,
) {
    val labels = LocalDialogLabels.current
    DisposableEffect(labels, text) {
        labels?.title = text
        onDispose { labels?.title = null }
    }
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Title,
        color = color,
    )
}

/** Supporting text for a dialog heading, using muted foreground. Read together with the title. */
@Composable
fun KuiDialogDescription(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.mutedForeground,
) {
    val labels = LocalDialogLabels.current
    DisposableEffect(labels, text) {
        labels?.description = text
        onDispose { labels?.description = null }
    }
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Body,
        color = color,
    )
}

/**
 * Main body of a [KuiDialog]. Scrolls when the dialog is taller than the window; call it directly
 * in the dialog, not inside another layout, so that the header and footer stay in place.
 */
@Composable
fun KuiDialogContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spacing = LocalKuiSpacing.current
    Column(
        modifier = Modifier
            .layoutId(ContentPart)
            .then(modifier)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = FocusRingSpace),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        content()
    }
}

/**
 * Action row at the bottom of a [KuiDialog]. Actions that do not fit next to each other, for
 * example at a large system font size, continue on the next line.
 */
@Composable
fun KuiDialogFooter(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spacing = LocalKuiSpacing.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

private object ContentPart

/** Text of the title and description, for accessibility services. */
private class DialogLabels {
    var title: String? by mutableStateOf(null)
    var description: String? by mutableStateOf(null)
}

private val LocalDialogLabels = staticCompositionLocalOf<DialogLabels?> { null }

/** The popup is as large as the window and starts in its corner, wherever it is called. */
private object WindowOrigin : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}
