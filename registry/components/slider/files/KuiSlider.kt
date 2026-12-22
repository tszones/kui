package dev.kui.components.slider

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Picks a number by dragging a thumb along a track.
 *
 * ```
 * var volume by remember { mutableStateOf(50f) }
 * KuiSlider(
 *     value = volume,
 *     onValueChange = { volume = it },
 *     modifier = Modifier.semantics { contentDescription = "Volume" },
 * )
 * ```
 *
 * It fills the available width. A finger has to move sideways before the thumb follows, so a page
 * can still be scrolled with a finger that starts on the slider. The arrow keys change the value by
 * one [step], and Page Up, Page Down, and the arrow keys with Shift by ten. Home and End go to the
 * ends. From right to left the slider is reversed.
 *
 * Name it for accessibility services, which can also change the value:
 * `Modifier.semantics { contentDescription = "Volume" }`.
 *
 * @param value where the thumb is. Values outside of [valueRange] are drawn at its end.
 * @param onValueChange called with another value while the user drags, taps, or presses a key.
 * @param modifier applied to the slider.
 * @param valueRange the smallest and the largest value.
 * @param step the distance between two values, counted from the smallest one. With `0f` there are
 *   no steps, and the keys then move by a hundredth of the range.
 * @param showSteps draws a dot at every step, if they are not too close together.
 * @param enabled when false, the slider is dimmed and cannot be focused or moved.
 * @param valueText what accessibility services say for a value, for example `{ "${it.toInt()} euros" }`.
 *   By default they say a percentage of the range.
 * @param onValueChangeFinished called when the user lets go of the thumb or the key, for work that is
 *   too much to do for every value.
 * @param interactionSource pass your own to observe focus and presses.
 */
@Composable
fun KuiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    step: Float = 1f,
    showSteps: Boolean = false,
    enabled: Boolean = true,
    valueText: ((Float) -> String)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val model = SliderModel(listOf(value), valueRange, step) { onValueChange(it[0]) }
    val focus = remember { FocusRequester() }
    val currentModel by rememberUpdatedState(model)
    Track(
        model = model,
        sources = listOf(source),
        focus = listOf(focus),
        showSteps = showSteps,
        enabled = enabled,
        onFinished = onValueChangeFinished,
        // One control for accessibility services, as large as the slider.
        modifier = modifier.thumb(0, { currentModel }, model, enabled, valueText, onValueChangeFinished, focus, source),
        thumb = { Thumb(source) },
    )
}

/**
 * Picks a range by dragging two thumbs along a track. They can meet, but not pass each other.
 *
 * ```
 * var price by remember { mutableStateOf(20f..80f) }
 * KuiRangeSlider(value = price, onValueChange = { price = it })
 * ```
 *
 * Works like [KuiSlider], with a tab stop for each thumb. Parameters that are not listed here are
 * the same.
 *
 * @param value from the first to the second thumb.
 * @param onValueChange called with another range while the user drags, taps, or presses a key.
 * @param startDescription name of the first thumb for accessibility services. Pass a localized text.
 * @param endDescription name of the second thumb.
 */
@Composable
fun KuiRangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    step: Float = 1f,
    showSteps: Boolean = false,
    enabled: Boolean = true,
    startDescription: String = "Minimum",
    endDescription: String = "Maximum",
    valueText: ((Float) -> String)? = null,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val sources = remember { List(2) { MutableInteractionSource() } }
    val focus = remember { List(2) { FocusRequester() } }
    val model = SliderModel(listOf(value.start, value.endInclusive), valueRange, step) { onValueChange(it[0]..it[1]) }
    val currentModel by rememberUpdatedState(model)
    Track(
        model = model,
        sources = sources,
        focus = focus,
        showSteps = showSteps,
        enabled = enabled,
        onFinished = onValueChangeFinished,
        modifier = modifier,
        thumb = { index ->
            Thumb(
                source = sources[index],
                modifier = Modifier
                    .semantics { contentDescription = if (index == 0) startDescription else endDescription }
                    .thumb(index, { currentModel }, model, enabled, valueText, onValueChangeFinished, focus[index], sources[index]),
            )
        },
    )
}

/** The numbers of a slider, and how they may change. */
private class SliderModel(
    val values: List<Float>,
    val range: ClosedFloatingPointRange<Float>,
    val step: Float,
    val onChange: (List<Float>) -> Unit,
) {
    val length = range.endInclusive - range.start

    val steps: Int = if (step > 0f && length > 0f) (length / step).roundToInt() else 0

    fun fractionOf(value: Float): Float = if (length > 0f) ((value - range.start) / length).coerceIn(0f, 1f) else 0f

    fun valueAt(fraction: Float): Float = range.start + fraction * length

    /** Moves one thumb to the step that is closest to [target], but not past its neighbor. */
    fun move(index: Int, target: Float): Boolean {
        if (length <= 0f || target.isNaN()) return false
        val from = values.getOrNull(index - 1)?.coerceIn(range) ?: range.start
        val to = values.getOrNull(index + 1)?.coerceIn(range) ?: range.endInclusive
        val next = onStep(target).coerceIn(minOf(from, to), maxOf(from, to))
        if (next == values[index]) return false
        onChange(values.toMutableList().also { it[index] = next })
        return true
    }

    /** With the decimals as they are written, because nine steps of 0.1 would not be 0.9 with floats. */
    private fun onStep(value: Float): Float {
        if (step <= 0f) return value
        val start = range.start.toString().toDouble()
        val size = step.toString().toDouble()
        return (start + ((value - start) / size).roundToLong() * size).toFloat()
    }

    /** The value after a key, or `null` for keys that do nothing here. */
    fun afterKey(index: Int, event: KeyEvent, direction: LayoutDirection): Float? {
        if (event.isAltPressed || event.isCtrlPressed || event.isMetaPressed) return null
        val value = values[index].coerceIn(range)
        val small = if (step > 0f) step else length / 100f
        val large = if (step > 0f) step * 10f else length / 10f
        val arrow = if (event.isShiftPressed) large else small
        val right = if (direction == LayoutDirection.Ltr) arrow else -arrow
        return when (event.key) {
            Key.DirectionRight -> value + right
            Key.DirectionLeft -> value - right
            Key.DirectionUp -> value + arrow
            Key.DirectionDown -> value - arrow
            Key.PageUp -> value + large
            Key.PageDown -> value - large
            Key.MoveHome -> range.start
            Key.MoveEnd -> range.endInclusive
            else -> null
        }
    }
}

/** Focus, keys, and what accessibility services see of one thumb. */
@Composable
private fun Modifier.thumb(
    index: Int,
    currentModel: () -> SliderModel,
    model: SliderModel,
    enabled: Boolean,
    valueText: ((Float) -> String)?,
    onFinished: (() -> Unit)?,
    focus: FocusRequester,
    source: MutableInteractionSource,
): Modifier {
    val direction = LocalLayoutDirection.current
    val changed = remember { booleanArrayOf(false) }
    return this
        .semantics {
            val value = model.values[index].coerceIn(model.range)
            progressBarRangeInfo = ProgressBarRangeInfo(value, model.range, (model.steps - 1).coerceAtLeast(0))
            if (valueText != null) stateDescription = valueText(value)
            if (!enabled) {
                disabled()
            } else {
                setProgress { target ->
                    currentModel().move(index, target).also { if (it) onFinished?.invoke() }
                }
            }
        }
        .onKeyEvent { event ->
            val target = if (enabled) currentModel().afterKey(index, event, direction) else null
            when {
                target == null -> false
                event.type == KeyEventType.KeyDown -> {
                    if (currentModel().move(index, target)) changed[0] = true
                    true
                }
                else -> {
                    if (changed[0]) onFinished?.invoke()
                    changed[0] = false
                    true
                }
            }
        }
        .focusRequester(focus)
        .focusable(enabled, source)
}

@Composable
private fun Thumb(source: MutableInteractionSource, modifier: Modifier = Modifier) {
    val colors = LocalKuiColors.current
    val size = LocalKuiControlSizes.current.icon
    val focusVisible by source.collectIsFocusVisibleAsState()
    Box(
        modifier
            .size(size)
            .kuiFocusRing(visible = focusVisible, color = colors.ring, cornerRadius = size / 2)
            .background(colors.background, CircleShape)
            .border(1.5.dp, colors.primary, CircleShape),
    )
}

@Composable
private fun Track(
    model: SliderModel,
    sources: List<MutableInteractionSource>,
    focus: List<FocusRequester>,
    showSteps: Boolean,
    enabled: Boolean,
    onFinished: (() -> Unit)?,
    modifier: Modifier,
    thumb: @Composable (Int) -> Unit,
) {
    val colors = LocalKuiColors.current
    val direction = LocalLayoutDirection.current
    val thumbSize = with(LocalDensity.current) { LocalKuiControlSizes.current.icon.toPx() }
    val currentModel by rememberUpdatedState(model)
    val currentFinished by rememberUpdatedState(onFinished)

    Layout(
        content = { for (index in model.values.indices) thumb(index) },
        modifier = modifier
            .fillMaxWidth()
            .height(LocalKuiControlSizes.current.medium)
            .alpha(if (enabled) 1f else 0.5f)
            .pointerInput(enabled, direction, thumbSize, sources) {
                if (enabled) {
                    followPointer(
                        model = { currentModel },
                        thumbSize = thumbSize,
                        rightToLeft = direction == LayoutDirection.Rtl,
                        sources = sources,
                        focus = focus,
                        onFinished = { currentFinished?.invoke() },
                    )
                }
            }
            .drawBehind {
                val from = if (model.values.size > 1) model.fractionOf(model.values.first()) else null
                val to = model.fractionOf(model.values.last())
                val room = size.width - thumbSize
                fun x(fraction: Float) = (thumbSize / 2 + fraction * room).let { if (direction == LayoutDirection.Rtl) size.width - it else it }
                val start = if (direction == LayoutDirection.Rtl) size.width else 0f
                drawTrack(0f, size.width, colors.primary.copy(alpha = colors.primary.alpha * 0.2f))
                drawTrack(if (from == null) start else x(from), x(to), colors.primary)
                if (showSteps && model.steps > 1 && room / model.steps >= 6.dp.toPx()) {
                    for (index in 0..model.steps) {
                        val fraction = (index * model.step / model.length).coerceAtMost(1f)
                        val isFilled = fraction <= to && (from == null || fraction >= from)
                        drawCircle(
                            color = if (isFilled) colors.primaryForeground else colors.mutedForeground,
                            radius = 1.dp.toPx(),
                            center = Offset(x(fraction), center.y),
                        )
                    }
                }
            },
    ) { measurables, constraints ->
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(constraints.minWidth, 240.dp.roundToPx())
        val height = constraints.maxHeight
        val thumbs = measurables.map { it.measure(Constraints()) }
        layout(width, height) {
            thumbs.forEachIndexed { index, thumb ->
                val x = model.fractionOf(model.values[index]) * (width - thumb.width)
                // The one that can still move is on top when both are at an end.
                val isOnTop = index == 0 && model.fractionOf(model.values[0]) > 0.5f
                thumb.placeRelative(x.roundToInt(), (height - thumb.height) / 2, zIndex = if (isOnTop) 1f else 0f)
            }
        }
    }
}

private fun DrawScope.drawTrack(from: Float, to: Float, color: Color) {
    val height = 6.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(minOf(from, to), (size.height - height) / 2),
        size = Size(abs(to - from), height),
        cornerRadius = CornerRadius(height / 2),
    )
}

/**
 * The thumb that is closest follows the mouse from the press on, and a finger as soon as it moves
 * sideways. A finger that moves up or down scrolls the page.
 */
private suspend fun PointerInputScope.followPointer(
    model: () -> SliderModel,
    thumbSize: Float,
    rightToLeft: Boolean,
    sources: List<MutableInteractionSource>,
    focus: List<FocusRequester>,
    onFinished: () -> Unit,
) = awaitEachGesture {
    val down = awaitFirstDown()
    val room = (size.width - thumbSize).coerceAtLeast(1f)

    fun centerOf(index: Int): Float {
        val x = thumbSize / 2 + model().run { fractionOf(values[index]) } * room
        return if (rightToLeft) size.width - x else x
    }

    /** `null` when two thumbs are in the same place, right where it was pressed. */
    fun thumbFor(x: Float): Int? {
        val last = model().values.lastIndex
        if (last == 0) return 0
        val first = abs(centerOf(0) - x)
        val second = abs(centerOf(last) - x)
        return when {
            first < second -> 0
            second < first -> last
            x == centerOf(0) -> null
            else -> if ((x > centerOf(0)) != rightToLeft) last else 0
        }
    }

    var index = thumbFor(down.position.x)
    // Pressed beside the middle of the thumb, it does not jump.
    val beside = down.position.x - centerOf(index ?: 0)
    val reach = if (down.type == PointerType.Mouse) thumbSize / 2 else thumbSize
    val grip = if (abs(beside) <= reach) beside else 0f
    var changed = false
    var press: Pair<MutableInteractionSource, PressInteraction.Press>? = null

    fun follow(x: Float) {
        val thumb = index ?: thumbFor(x) ?: return
        index = thumb
        if (press == null) {
            val interaction = PressInteraction.Press(down.position)
            press = sources[thumb] to interaction
            sources[thumb].tryEmit(interaction)
            if (down.type == PointerType.Mouse) focus[thumb].requestFocus()
        }
        var position = (x - grip - thumbSize / 2) / room
        if (rightToLeft) position = (size.width - (x - grip) - thumbSize / 2) / room
        if (model().run { move(thumb, valueAt(position.coerceIn(0f, 1f))) }) changed = true
    }

    try {
        if (down.type == PointerType.Mouse) {
            down.consume()
            follow(down.position.x)
        } else {
            val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            if (start == null) {
                val up = currentEvent.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                val moved = (up.position - down.position).getDistance()
                if (up.changedToUp() && moved <= viewConfiguration.touchSlop) {
                    up.consume()
                    follow(down.position.x)
                }
                return@awaitEachGesture
            }
            follow(start.position.x)
        }
        drag(down.id) {
            it.consume()
            follow(it.position.x)
        }
    } finally {
        press?.let { (source, interaction) -> source.tryEmit(PressInteraction.Release(interaction)) }
        if (changed) onFinished()
    }
}
