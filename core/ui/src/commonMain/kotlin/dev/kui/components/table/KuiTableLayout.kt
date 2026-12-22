package dev.kui.components.table

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.node.requireLayoutDirection
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Widths of the columns in pixels.
 *
 * @param natural width of the widest cell of each column. Only read for [KuiTableWidth.Content].
 * @param available width to fill, or 0 when there is no limit.
 */
internal fun Density.kuiTableWidths(widths: List<KuiTableWidth>, natural: IntArray, available: Int): IntArray {
    val result = IntArray(widths.size) { i ->
        when (val width = widths[i]) {
            is KuiTableWidth.Content -> natural[i].coerceAtMost(width.max.roundToPx())
            is KuiTableWidth.Share -> width.min.roundToPx()
            is KuiTableWidth.Fixed -> width.width.roundToPx()
        }
    }
    if (result.sum() >= available) return result

    // A share that would be narrower than its minimum gets the minimum, and the others divide the rest.
    var open = widths.indices.filter { widths[it] is KuiTableWidth.Share }
    if (open.isNotEmpty()) {
        fun weight(i: Int) = (widths[i] as KuiTableWidth.Share).weight
        while (true) {
            val rest = available - result.indices.sumOf { if (it in open) 0 else result[it] }
            val unit = rest / open.map(::weight).sum()
            val narrow = open.filter { weight(it) * unit < result[it] }
            if (narrow.isEmpty()) {
                result.fill(open, rest) { weight(it) }
                return result
            }
            open = open - narrow.toSet()
        }
    }
    val content = widths.indices.filter { widths[it] is KuiTableWidth.Content }
    if (content.isNotEmpty()) {
        val rest = available - result.indices.sumOf { if (it in content) 0 else result[it] }
        val before = result.copyOf()
        result.fill(content, rest) { before[it].coerceAtLeast(1).toFloat() }
    }
    return result
}

/** Divides [space] among [columns] without losing a pixel to rounding. */
private fun IntArray.fill(columns: List<Int>, space: Int, weight: (Int) -> Float) {
    val total = columns.map(weight).sum()
    var used = 0f
    var end = 0
    for (i in columns) {
        used += weight(i)
        val next = (space * (used / total)).roundToInt()
        this[i] = next - end
        end = next
    }
}

/** What the rows of a table share: where the columns are. */
internal interface KuiTableGrid {
    val horizontal: ScrollState

    /** Where each column starts, and after the last one where it ends. */
    val starts: IntArray

    /** How many columns at the start stay in place. */
    val pinned: Int

    /** Height of the header when it stays in place, and otherwise 0. */
    val coveredTop: Int

    val pinnedWidth: Int get() = starts[pinned.coerceAtMost(starts.lastIndex)]
}

/** Columns that depend on their content. The table writes them while it measures, before it measures the rows. */
internal class KuiMeasuredGrid(override val horizontal: ScrollState) : KuiTableGrid {
    override var starts = IntArray(1)
        private set
    override var pinned = 0
        private set
    override var coveredTop by mutableIntStateOf(0)

    /** Goes up when the columns change. */
    var version = 0
        private set

    fun update(widths: IntArray, pinned: Int) {
        val next = widths.toStarts()
        if (!next.contentEquals(starts) || this.pinned != pinned) version++
        starts = next
        this.pinned = pinned
    }
}

internal fun IntArray.toStarts(): IntArray {
    val starts = IntArray(size + 1)
    for (i in indices) starts[i + 1] = starts[i] + this[i]
    return starts
}

/** Where a cell is. The row hands it to its layout. */
internal class KuiTableCellPlace(val column: Int, val span: Int) : ParentDataModifier {
    /** Written by the row, for the background of a cell that stays in place. */
    var top = 0
    var rowHeight = 0
    var pinned = false

    override fun Density.modifyParentData(parentData: Any?) = this@KuiTableCellPlace
}

/** Lets the table ask a row for the widths of its cells before it measures anything. */
internal class KuiTableRowPlace(columns: Int) : ParentDataModifier {
    val natural = IntArray(columns)

    override fun Density.modifyParentData(parentData: Any?) = this@KuiTableRowPlace
}

/** Puts the cells of one row under those of the others. */
internal class KuiTableRowPolicy(private val grid: KuiTableGrid, private val minHeight: Dp, private val place: KuiTableRowPlace? = null) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val starts = grid.starts
        val last = starts.lastIndex
        val cells = measurables.map { measurable ->
            val cell = measurable.parentData as KuiTableCellPlace
            val from = cell.column.coerceAtMost(last)
            val to = (cell.column + cell.span).coerceAtMost(last)
            val width = starts[to] - starts[from]
            // A label across several columns keeps the size of its text, so that it can move inside of them.
            val moves = grid.pinned > 0 && cell.column == 0 && to > grid.pinned
            cell.pinned = to <= grid.pinned
            measurable.measure(Constraints(minWidth = if (moves) 0 else width, maxWidth = width))
        }
        val height = maxOf(minHeight.roundToPx(), cells.maxOfOrNull { it.height } ?: 0)
        return layout(constraints.minWidth, height) {
            val scrolled = grid.horizontal.value
            cells.forEachIndexed { i, placeable ->
                val cell = measurables[i].parentData as KuiTableCellPlace
                val from = cell.column.coerceAtMost(last)
                val end = starts[(cell.column + cell.span).coerceAtMost(last)]
                val x = when {
                    cell.pinned -> starts[from] + scrolled
                    grid.pinned > 0 && cell.column == 0 -> minOf(scrolled, end - placeable.width)
                    else -> starts[from]
                }
                cell.top = (height - placeable.height) / 2
                cell.rowHeight = height
                placeable.placeRelative(x, cell.top, zIndex = if (cell.pinned) 1f else 0f)
            }
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val natural = place?.natural ?: return grid.starts.last()
        natural.fill(0)
        for (measurable in measurables) {
            val cell = measurable.parentData as KuiTableCellPlace
            // A cell across several columns wraps instead of making them wider.
            if (cell.span == 1 && cell.column < natural.size) {
                natural[cell.column] = measurable.maxIntrinsicWidth(Constraints.Infinity)
            }
        }
        return natural.sum()
    }
}

/**
 * Constraints for a row of the table.
 *
 * Compose measures a row again only when its constraints change, and the width of the whole table
 * can stay the same while the columns in it change. The limit for the height is not used for anything
 * else, so it carries the version of the columns.
 */
private fun KuiMeasuredGrid.rowConstraints(width: Int) = Constraints(minWidth = width, maxWidth = width, maxHeight = 20_000 + version % 10_000)

/** Header, rows, and footer below each other. */
internal class KuiTablePolicy(
    private val grid: KuiMeasuredGrid,
    private val widths: List<KuiTableWidth>,
    private val pinFirst: Boolean,
    private val vertical: ScrollState?,
    private val barSpace: Dp,
) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        // The scroll modifiers take away the limits and leave the size of the visible part as the minimum.
        val available = constraints.minWidth
        val rows = measurables.flatten()
        val natural = IntArray(widths.size)
        if (widths.any { it is KuiTableWidth.Content }) {
            for (row in rows) {
                val place = row.parentData as? KuiTableRowPlace ?: continue
                row.maxIntrinsicWidth(Constraints.Infinity)
                for (i in natural.indices) natural[i] = maxOf(natural[i], place.natural[i])
            }
        }
        val columns = kuiTableWidths(widths, natural, available)
        // On a narrow screen a wide first column would leave no room for the others.
        val pin = pinFirst && columns.isNotEmpty() && available - columns[0] >= 96.dp.roundToPx()
        grid.update(columns, if (pin) 1 else 0)
        val width = maxOf(columns.sum(), available)

        val rowConstraints = grid.rowConstraints(width)
        val header = measurables[0].map { it.measure(rowConstraints) }
        val others = (measurables[1] + measurables[2]).map { it.measure(rowConstraints) }
        val headerHeight = header.sumOf { it.height }
        grid.coveredTop = if (vertical != null) headerHeight else 0
        val space = if (available in 1..<width) barSpace.roundToPx() else 0
        val height = constraints.constrainHeight(headerHeight + others.sumOf { it.height } + space)
        return layout(width, height) {
            var y = headerHeight
            for (row in others) {
                row.placeRelative(0, y)
                y += row.height
            }
            y = vertical?.value ?: 0
            for (row in header) {
                row.placeRelative(0, y, zIndex = 1f)
                y += row.height
            }
        }
    }
}

/**
 * Scrolls a row or cell that gets focus out from under the header and the columns that stay in place.
 * Without it, focus moves to something that is covered.
 */
internal fun Modifier.kuiTableIntoView(grid: KuiTableGrid, cell: KuiTableCellPlace? = null): Modifier =
    this then KuiTableIntoViewElement(grid, cell)

private data class KuiTableIntoViewElement(val grid: KuiTableGrid, val cell: KuiTableCellPlace?) : ModifierNodeElement<KuiTableIntoViewNode>() {
    override fun create() = KuiTableIntoViewNode(grid, cell)

    override fun update(node: KuiTableIntoViewNode) {
        node.grid = grid
        node.cell = cell
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "kuiTableIntoView"
    }
}

private class KuiTableIntoViewNode(var grid: KuiTableGrid, var cell: KuiTableCellPlace?) : Modifier.Node(), FocusEventModifierNode {
    private var focused = false

    override fun onFocusEvent(focusState: FocusState) {
        val appears = focusState.hasFocus && !focused
        focused = focusState.hasFocus
        if (!appears) return
        coroutineScope.launch {
            bringIntoView {
                val size = requireLayoutCoordinates().takeIf { it.isAttached }?.size?.toSize() ?: return@bringIntoView null
                // A row is wider than what is visible, and which part of it is does not matter.
                val covered = cell?.let { if (it.pinned) 0 else grid.pinnedWidth }?.toFloat() ?: 0f
                val rtl = requireLayoutDirection() == LayoutDirection.Rtl
                Rect(
                    left = if (rtl) 0f else -covered,
                    top = -grid.coveredTop.toFloat(),
                    right = size.width + if (rtl) covered else 0f,
                    bottom = size.height,
                )
            }
        }
    }
}
