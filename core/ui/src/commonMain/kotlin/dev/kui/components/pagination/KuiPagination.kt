package dev.kui.components.pagination

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing

/**
 * Goes through a list that is split into pages.
 *
 * ```
 * var page by remember { mutableStateOf(0) }
 *
 * KuiPagination(page = page, pageCount = 20, onPageChange = { page = it })
 * ```
 *
 * It shows the first and the last page, and the ones around the current page. There are always as
 * many places, so the buttons stay where they are while one clicks through. In a narrow space it
 * shows "Page 3 of 20" instead of the numbers, and then only arrows for back and forward.
 *
 * Every button is a stop for the Tab key.
 *
 * @param page the current page. The first one is 0. A page that does not exist counts as the nearest one.
 * @param pageCount how many pages there are.
 * @param onPageChange called with the page to go to. It is never the current one.
 * @param modifier applied to the row.
 * @param siblings how many pages to show on each side of the current one.
 * @param previousLabel name of the button that goes back.
 * @param nextLabel name of the button that goes forward.
 * @param pageDescription what accessibility services say for a page number. It gets the number on the button.
 * @param summary what replaces the numbers in a narrow space. It gets the number of the page and of all pages.
 */
@Composable
fun KuiPagination(
    page: Int,
    pageCount: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    siblings: Int = 1,
    previousLabel: String = "Previous",
    nextLabel: String = "Next",
    pageDescription: (page: Int) -> String = { "Page $it" },
    summary: (page: Int, pageCount: Int) -> String = { current, count -> "Page $current of $count" },
) {
    val count = maxOf(1, pageCount)
    // From here on, pages have the numbers that people see.
    val current = page.coerceIn(0, count - 1) + 1
    val goTo = { number: Int -> onPageChange(number - 1) }
    val spacing = LocalKuiSpacing.current
    val colors = LocalKuiColors.current

    Layout(
        contents = listOf(
            { StepButton(previousLabel, forward = false, enabled = current > 1) { goTo(current - 1) } },
            { StepButton(nextLabel, forward = true, enabled = current < count) { goTo(current + 1) } },
            {
                pagesToShow(current, count, siblings).forEach { shown ->
                    // Focus stays on a page that moves to another place.
                    key(shown) {
                        if (shown > 0) {
                            PageButton(shown, shown == current, pageDescription(shown)) { if (shown != current) goTo(shown) }
                        } else {
                            Ellipsis()
                        }
                    }
                }
            },
            {
                BasicText(
                    text = summary(current, count),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = LocalKuiTypography.current.label.copy(color = colors.foreground, textAlign = TextAlign.Center),
                )
            },
        ),
        modifier = modifier.semantics { isTraversalGroup = true },
    ) { (previousSlot, nextSlot, pageSlots, summarySlot), constraints ->
        val gap = spacing.xs.roundToPx()
        val previous = previousSlot.first()
        val next = nextSlot.first()
        val steps = previous.maxIntrinsicWidth(Constraints.Infinity) + next.maxIntrinsicWidth(Constraints.Infinity)
        // The last page is always there and the widest, so nothing moves from page 9 to page 10.
        val cell = pageSlots.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val full = steps + (cell + gap) * pageSlots.size + gap
        val text = summarySlot.first()
        val compact = steps + text.maxIntrinsicWidth(Constraints.Infinity) + spacing.md.roundToPx() * 2

        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val showsPages = full <= constraints.maxWidth
        val labelled = compact <= constraints.maxWidth
        // A step button that gets less than it wants leaves out its label.
        fun Int.fits() = if (showsPages || labelled) loose else Constraints(maxWidth = this, maxHeight = loose.maxHeight)
        val back = previous.measure(previous.minIntrinsicWidth(Constraints.Infinity).fits())
        val forward = next.measure(next.minIntrinsicWidth(Constraints.Infinity).fits())
        val middle = if (showsPages) {
            pageSlots.map { it.measure(loose.copy(minWidth = cell, maxWidth = cell)) }
        } else {
            val room = constraints.maxWidth - back.width - forward.width - gap * 2
            listOf(text.measure(loose.copy(maxWidth = maxOf(0, room))))
        }

        val content = back.width + forward.width + middle.sumOf { it.width + gap } + gap
        // The summary changes its width with the page. The buttons are at the ends, where they do not follow it.
        val width = if (showsPages) maxOf(content, constraints.minWidth) else constraints.maxWidth
        val height = maxOf(back.height, forward.height, middle.maxOf { it.height }).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            fun top(own: Int) = (height - own) / 2
            if (showsPages) {
                var x = (width - content) / 2
                back.placeRelative(x, top(back.height))
                x += back.width + gap
                for (place in middle) {
                    place.placeRelative(x, top(place.height))
                    x += place.width + gap
                }
                forward.placeRelative(x, top(forward.height))
            } else {
                back.placeRelative(0, top(back.height))
                forward.placeRelative(width - forward.width, top(forward.height))
                val label = middle.single()
                val room = width - back.width - forward.width
                label.placeRelative(back.width + (room - label.width) / 2, top(label.height))
            }
        }
    }
}

/**
 * The pages to show, from first to last. Numbers below 1 stand for pages that are left out, a
 * different one in each gap. A gap is never a single page, because its number fits in there as well.
 */
internal fun pagesToShow(current: Int, count: Int, siblings: Int): List<Int> {
    val around = maxOf(0, siblings)
    // First, last, current, its neighbors on both sides, and two gaps.
    val places = around * 2 + 5
    if (count <= places) return (1..count).toList()
    val edge = places - 2
    return when {
        current <= edge - around -> (1..edge) + listOf(0, count)
        current > count - (edge - around) -> listOf(1, 0) + (count - edge + 1..count)
        else -> listOf(1, 0) + (current - around..current + around) + listOf(-1, count)
    }
}

@Composable
private fun PageButton(page: Int, current: Boolean, description: String, onClick: () -> Unit) {
    PaginationButton(enabled = true, current = current, description = description, onClick = onClick) { color ->
        BasicText(
            text = page.toString(),
            modifier = Modifier.padding(horizontal = 8.dp),
            style = LocalKuiTypography.current.label.copy(color = color),
        )
    }
}

@Composable
private fun StepButton(label: String, forward: Boolean, enabled: Boolean, onClick: () -> Unit) {
    PaginationButton(enabled = enabled, current = false, description = label, onClick = onClick) { color ->
        Layout(
            contents = listOf(
                { Chevron(color, forward) },
                { BasicText(label, style = LocalKuiTypography.current.label.copy(color = color), maxLines = 1) },
            ),
            // The minimum is the arrow alone, which is what is left when there is no room for the label.
            measurePolicy = StepMeasurePolicy(forward),
        )
    }
}

private class StepMeasurePolicy(private val forward: Boolean) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(
        measurables: List<List<Measurable>>,
        constraints: Constraints,
    ): MeasureResult {
        val (arrow, label) = measurables.map { it.first() }
        val padding = 10.dp.roundToPx()
        val gap = 4.dp.roundToPx()
        val chevron = arrow.measure(Constraints())
        val labelWidth = label.maxIntrinsicWidth(Constraints.Infinity)
        val wide = padding * 2 + chevron.width + gap + labelWidth
        if (wide > constraints.maxWidth) {
            val width = maxOf(chevron.width, constraints.minWidth)
            return layout(width, maxOf(chevron.height, constraints.minHeight)) {
                chevron.placeRelative((width - chevron.width) / 2, (maxOf(chevron.height, constraints.minHeight) - chevron.height) / 2)
            }
        }
        val text = label.measure(Constraints())
        val width = maxOf(wide, constraints.minWidth)
        val height = maxOf(chevron.height, text.height, constraints.minHeight)
        return layout(width, height) {
            val start = (width - wide) / 2 + padding
            chevron.placeRelative(if (forward) start + text.width + gap else start, (height - chevron.height) / 2)
            text.placeRelative(if (forward) start else start + chevron.width + gap, (height - text.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurables: List<List<IntrinsicMeasurable>>,
        height: Int,
    ): Int = measurables.first().first().maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurables: List<List<IntrinsicMeasurable>>,
        height: Int,
    ): Int = 20.dp.roundToPx() + 4.dp.roundToPx() + measurables.sumOf { it.first().maxIntrinsicWidth(height) }
}

/** What all buttons of the row have in common. The accent fill shows hover, a border the current page. */
@Composable
private fun PaginationButton(
    enabled: Boolean,
    current: Boolean,
    description: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()
    val background by animateColorAsState(
        targetValue = when {
            enabled && (hovered || pressed) -> colors.accent
            current -> colors.background
            // Not Color.Transparent, which is black: the button would darken on its way to the accent.
            else -> colors.accent.copy(alpha = 0f)
        },
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-pagination-background",
    )
    val shape = RoundedCornerShape(radius.md)
    val size = LocalKuiControlSizes.current.medium

    Box(
        modifier = Modifier
            .kuiFocusRing(focusVisible, colors.ring, radius.md)
            .alpha(if (enabled) 1f else 0.5f)
            .defaultMinSize(minWidth = size, minHeight = size)
            .clip(shape)
            .background(background)
            .then(if (current) Modifier.border(1.dp, colors.border, shape) else Modifier)
            .clickable(
                interactionSource = source,
                indication = null,
                // Someone who has just arrived at the last page with this button keeps the focus.
                enabled = enabled || focused,
                role = Role.Button,
                onClick = { if (enabled) onClick() },
            )
            .semantics {
                contentDescription = description
                if (current) selected = true
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.clearAndSetSemantics { }) { content(if (hovered && enabled) colors.accentForeground else colors.foreground) }
    }
}

@Composable
private fun Ellipsis() {
    val color = LocalKuiColors.current.mutedForeground
    Box(Modifier.size(LocalKuiControlSizes.current.medium), Alignment.Center) {
        Canvas(Modifier.size(16.dp)) {
            for (x in listOf(3f, 8f, 13f)) drawCircle(color, 1.25.dp.toPx(), center.copy(x = x.dp.toPx()))
        }
    }
}

@Composable
private fun Chevron(color: Color, forward: Boolean) {
    Canvas(Modifier.size(16.dp)) {
        val right = forward == (layoutDirection == LayoutDirection.Ltr)
        fun x(value: Float) = (if (right) value else 16f - value).dp.toPx()
        val path = Path().apply {
            moveTo(x(6f), 4.dp.toPx())
            lineTo(x(10f), 8.dp.toPx())
            lineTo(x(6f), 12.dp.toPx())
        }
        drawPath(path, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
