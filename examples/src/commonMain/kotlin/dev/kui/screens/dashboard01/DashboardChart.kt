package dev.kui.screens.dashboard01

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.kuiFocusRing
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Sales over time as a line. Pointing at it, dragging a finger over it, or the arrow keys show the number of one day.
 * It fills the size that [modifier] gives it.
 */
@Composable
internal fun DashboardChart(sales: List<DashboardSales>, modifier: Modifier = Modifier) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val labels: TextStyle = LocalKuiTypography.current.caption.copy(color = colors.mutedForeground)
    val measurer = rememberTextMeasurer()
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    var selected by remember(sales) { mutableStateOf<Int?>(null) }
    val step = remember(sales) { stepFor(sales.maxOfOrNull { it.dollars } ?: 0.0) }
    val top = remember(sales, step) { step * ceil((sales.maxOfOrNull { it.dollars } ?: 0.0) / step).coerceAtLeast(1.0) }
    val ticks = remember(step, top) { List((top / step).roundToInt() + 1) { measurer.measure(dollars(it * step), labels) } }
    val names = remember(sales, labels) { sales.map { measurer.measure(it.label, labels) } }
    LaunchedEffect(focused) { if (!focused) selected = null else if (selected == null) selected = sales.lastIndex }

    val best = sales.maxByOrNull { it.dollars }
    val summary = "Sales: ${dollars(sales.sumOf { it.dollars })} in all" + if (best == null) "" else ", most on ${best.label} with ${dollars(best.dollars)}"

    // Time goes from left to right in every language, as in most charts.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier) {
            val gap = 8.dp
            fun plotStart(density: Density) = with(density) { ticks.maxOf { it.size.width } + gap.toPx() }
            /** Half a marker is outside of the line, so there is room for it. */
            fun plotWidth(width: Float, density: Density) = width - plotStart(density) - with(density) { 6.dp.toPx() }
            fun nearest(x: Float, width: Float, density: Density) =
                ((x - plotStart(density)) / plotWidth(width, density) * sales.lastIndex).roundToInt().coerceIn(sales.indices)

            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics {
                        contentDescription = summary
                        selected?.let { stateDescription = "${sales[it].label}, ${dollars(sales[it].dollars)}" }
                    }
                    .kuiFocusRing(focused, colors.ring, radius.sm)
                    .onKeyEvent { event ->
                        val current = selected ?: sales.lastIndex
                        val next = when (event.key) {
                            Key.DirectionLeft -> current - 1
                            Key.DirectionRight -> current + 1
                            Key.MoveHome -> 0
                            Key.MoveEnd -> sales.lastIndex
                            else -> return@onKeyEvent false
                        }
                        if (event.type == KeyEventType.KeyDown) selected = next.coerceIn(sales.indices)
                        true
                    }
                    .focusable(interactionSource = interactions)
                    .pointerInput(sales) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pointer = event.changes.first()
                                if (pointer.type != PointerType.Mouse) continue
                                selected = if (event.type == PointerEventType.Exit) null else nearest(pointer.position.x, size.width.toFloat(), this)
                            }
                        }
                    }
                    .pointerInput(sales) {
                        // Up and down still scrolls the page.
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            if (down.type == PointerType.Mouse) return@awaitEachGesture
                            fun select(x: Float) { selected = nearest(x, size.width.toFloat(), this) }
                            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                            if (drag != null) {
                                select(drag.position.x)
                                horizontalDrag(drag.id) { change -> select(change.position.x); change.consume() }
                            } else {
                                val tap = currentEvent.changes.find { it.id == down.id && !it.pressed && !it.isConsumed }
                                if (tap != null) select(tap.position.x)
                            }
                        }
                    },
            ) {
                if (sales.isEmpty()) return@Canvas
                val labelHeight = names.maxOf { it.size.height }
                val start = plotStart(this)
                val width = plotWidth(size.width, this)
                val first = ticks.first().size.height / 2f
                val height = size.height - labelHeight - gap.toPx() - first
                fun y(dollars: Double) = first + height * (1 - dollars / top).toFloat()
                fun x(index: Int) = start + if (sales.size == 1) width / 2 else width * index / sales.lastIndex

                ticks.forEachIndexed { index, text ->
                    val at = y(index * step)
                    drawLine(colors.border, Offset(start, at), Offset(size.width, at), 1.dp.toPx())
                    drawText(text, topLeft = Offset(start - gap.toPx() - text.size.width, at - text.size.height / 2f))
                }
                // As many names as fit, evenly spaced, from the last one back.
                val widest = names.maxOf { it.size.width } + 24.dp.toPx()
                val every = ceil(widest / (width / sales.lastIndex.coerceAtLeast(1))).toInt().coerceAtLeast(1)
                var end = size.width
                for (index in sales.lastIndex downTo 0 step every) {
                    val text = names[index]
                    val left = (x(index) - text.size.width / 2f).coerceAtMost(size.width - text.size.width)
                    // The last one is moved in, so the one before may have no room.
                    if (left < start - gap.toPx() || left + text.size.width > end) continue
                    drawText(text, topLeft = Offset(left, size.height - labelHeight))
                    end = left - 12.dp.toPx()
                }

                val line = Path().apply {
                    sales.forEachIndexed { index, point -> if (index == 0) moveTo(x(0), y(point.dollars)) else lineTo(x(index), y(point.dollars)) }
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(x(sales.lastIndex), y(0.0))
                    lineTo(x(0), y(0.0))
                    close()
                }
                drawPath(area, colors.foreground, alpha = 0.06f)
                drawPath(line, colors.foreground, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                selected?.let {
                    val point = Offset(x(it), y(sales[it].dollars))
                    drawLine(colors.mutedForeground, Offset(point.x, first), Offset(point.x, y(0.0)), 1.dp.toPx())
                    drawCircle(colors.card, 6.dp.toPx(), point)
                    drawCircle(colors.foreground, 4.dp.toPx(), point)
                }
            }

            selected?.let { index ->
                Column(
                    Modifier
                        .layout { measurable, constraints ->
                            val tip = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                            val width = constraints.maxWidth.toFloat()
                            val at = plotStart(this) + plotWidth(width, this) * index / sales.lastIndex.coerceAtLeast(1)
                            // Next to the line, on the side with more room.
                            val left = if (at > width / 2) at - tip.width - 12.dp.toPx() else at + 12.dp.toPx()
                            layout(constraints.maxWidth, tip.height) { tip.place(left.roundToInt(), 0) }
                        }
                        .background(colors.card, RoundedCornerShape(radius.md))
                        .border(1.dp, colors.border, RoundedCornerShape(radius.md))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        // The chart says the same.
                        .clearAndSetSemantics { },
                ) {
                    KuiText(dollars(sales[index].dollars), variant = KuiTextVariant.Label)
                    KuiText(sales[index].label, variant = KuiTextVariant.Caption, color = colors.mutedForeground)
                }
            }
        }
    }
}

/** The distance between two lines: 1, 2, or 5 with zeros, so that there are 3 to 5 of them up to [most]. */
private fun stepFor(most: Double): Double {
    if (most <= 0) return 100.0
    val rough = most / 4
    val magnitude = 10.0.pow(floor(log10(rough)))
    return magnitude * when {
        rough / magnitude <= 1 -> 1
        rough / magnitude <= 2 -> 2
        rough / magnitude <= 5 -> 5
        else -> 10
    }
}
