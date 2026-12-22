package dev.kui.components.datatable

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.table.KuiTableCellPlace
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography

/**
 * The titles, the arrows of the order, and the ends of the columns that can be dragged.
 *
 * The whole header watches the pointer, not each cell: the end of a column moves while it is dragged,
 * and a cell would then measure the way from a place that moves along.
 */
@Composable
internal fun <T> DataTableHeader(
    style: DataTableStyle,
    columns: List<KuiDataTableColumn<T>>,
    sort: KuiDataTableSort?,
    actions: DataTableActions<T>,
    touch: Boolean,
    labels: KuiDataTableLabels,
    allSelected: ToggleableState,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val grid = style.grid
    // The column whose end is under the pointer or dragged.
    var edge by remember { mutableStateOf<Int?>(null) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    RowLayout(
        grid = grid,
        modifier = Modifier
            .onSizeChanged { style.state.headerHeight = it.height }
            .pointerInput(grid, actions, touch, rtl) { headerInput(grid, actions, touch, rtl) { edge = it } }
            .drawWithContent {
                drawRect(style.color)
                drawRowLine(colors.border)
                drawContent()
                drawEdges(grid, edge, colors.border, colors.ring)
            },
    ) { at ->
        val column = columns[at]
        if (column.isSelect) {
            SelectCell(style, row = -1, state = allSelected, name = labels.selectAll, tint = null, line = true, onClick = { actions.header(at) })
            return@RowLayout
        }
        val sortable = column.sortable && actions.sortable
        val order = sort?.takeIf { it.column == column.key }
        val place = remember(at) { KuiTableCellPlace(at, 1) }
        Box(
            modifier = place
                .semantics(mergeDescendants = true) {
                    collectionItemInfo = CollectionItemInfo(0, 1, at, 1)
                    heading()
                    if (sortable) {
                        role = Role.Button
                        if (order != null) stateDescription = if (order.descending) labels.descending else labels.ascending
                        onClick { actions.header(at); true }
                    }
                }
                .cellBackground(style, place, row = -1, tint = null, line = true)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            contentAlignment = CenteredVertically(column.align),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                DataTableText(column.title, column.align, LocalKuiTypography.current.label, Modifier.weight(1f, fill = false))
                if (sortable) SortArrow(order, colors.foreground, colors.mutedForeground)
            }
        }
    }
}

/** A line that runs below the header while rows are on their way and older ones are still shown. */
@Composable
internal fun LoadingLine(description: String, modifier: Modifier = Modifier) {
    val color = LocalKuiColors.current.primary
    val position by if (LocalKuiMotion.current.baseMillis > 0) {
        rememberInfiniteTransition(label = "kui-data-table-loading").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1200, easing = LinearEasing)),
            label = "kui-data-table-loading-position",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }
    Canvas(modifier.fillMaxWidth().height(2.dp).semantics { contentDescription = description }.progressSemantics()) {
        val length = size.width * 0.3f
        val start = (size.width + length) * position - length
        val from = start.coerceAtLeast(0f)
        val width = (start + length).coerceAtMost(size.width) - from
        drawRect(color, Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - from - width else from, 0f), Size(width, size.height))
    }
}

/** Two small arrows while the column could be sorted, and a larger one when it is. */
@Composable
private fun SortArrow(order: KuiDataTableSort?, color: Color, muted: Color) {
    Canvas(Modifier.size(12.dp, 16.dp)) {
        fun arrow(tip: Float, end: Float, half: Float, color: Color) {
            val middle = size.width / 2
            val path = Path().apply {
                moveTo(middle - half.dp.toPx(), end.dp.toPx())
                lineTo(middle, tip.dp.toPx())
                lineTo(middle + half.dp.toPx(), end.dp.toPx())
            }
            drawPath(path, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        when {
            order == null -> {
                arrow(tip = 4f, end = 6.5f, half = 2.5f, color = muted)
                arrow(tip = 12f, end = 9.5f, half = 2.5f, color = muted)
            }
            order.descending -> arrow(tip = 10f, end = 6f, half = 4f, color = color)
            else -> arrow(tip = 6f, end = 10f, half = 4f, color = color)
        }
    }
}

/** A short line at the end of each column that can be dragged, and a strong one where the pointer is. */
private fun DrawScope.drawEdges(grid: DataTableGrid, active: Int?, color: Color, strong: Color) {
    val scrolled = grid.horizontal.value
    fun line(column: Int, inset: Float, width: Float, color: Color) {
        val end = grid.endOf(column).toFloat()
        val x = (if (layoutDirection == LayoutDirection.Rtl) size.width - end else end - width)
        drawRect(color, Offset(x, inset), Size(width, size.height - inset * 2))
    }
    grid.columns.forEachIndexed { i, column ->
        if (!column.resizable || i == active) return@forEachIndexed
        if (i >= grid.pinned && grid.endOf(i) - scrolled <= grid.pinnedWidth) return@forEachIndexed
        line(i, inset = size.height / 4, width = 1.dp.toPx(), color = color)
    }
    if (active != null && active < grid.columns.size) line(active, inset = 0f, width = 2.dp.toPx(), color = strong)
}

private suspend fun PointerInputScope.headerInput(
    grid: DataTableGrid,
    actions: DataTableActions<*>,
    touch: Boolean,
    rtl: Boolean,
    onEdge: (Int?) -> Unit,
) {
    val reach = (if (touch) 16.dp else 6.dp).toPx()
    fun along(position: Offset) = if (rtl) size.width - position.x else position.x
    var lastTap = Long.MIN_VALUE / 2
    var lastEdge: Int? = null
    awaitEachGesture {
        // Shows where a column can be dragged before the button is pressed.
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.first()
            if (event.type == PointerEventType.Press) {
                if (change.isConsumed || change.type == PointerType.Mouse && !event.buttons.isPrimaryPressed) return@awaitEachGesture
                val start = along(change.position)
                val column = grid.edgeAt(start, reach)
                if (column == null) {
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    up.consume()
                    val clicked = grid.columnAt(along(up.position))
                    actions.press(-1, clicked)
                    actions.header(clicked)
                    return@awaitEachGesture
                }
                change.consume()
                onEdge(column)
                val width = (grid.starts[column + 1] - grid.starts[column]).toFloat()
                var moved = false
                drag(change.id) {
                    it.consume()
                    val distance = along(it.position) - start
                    if (moved || distance != 0f) {
                        moved = true
                        grid.resize(column, width + distance)
                    }
                }
                val time = currentEvent.changes.first().uptimeMillis
                if (!moved) {
                    // Twice on the same end: back to the width it started with.
                    if (lastEdge == column && time - lastTap < viewConfiguration.doubleTapTimeoutMillis) grid.reset(column)
                    lastTap = time
                    lastEdge = column
                }
                onEdge(if (touch) null else grid.edgeAt(along(currentEvent.changes.first().position), reach))
                return@awaitEachGesture
            }
            onEdge(if (event.type == PointerEventType.Exit || change.type != PointerType.Mouse) null else grid.edgeAt(along(change.position), reach))
        }
    }
}
