package dev.kui.components.datatable

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.table.KuiTableGrid
import dev.kui.components.table.toStarts
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Where the columns of a data table are. Nothing is measured for it, so it is known before the rows
 * are, and only the layout runs again while a column is dragged.
 */
internal class DataTableGrid(private val state: KuiDataTableState) : KuiTableGrid {
    override val horizontal get() = state.horizontal
    override val coveredTop get() = state.headerHeight

    var columns by mutableStateOf<List<KuiDataTableColumn<*>>>(emptyList())
    var pinFirst by mutableStateOf(false)
    var density by mutableStateOf(Density(1f))

    /** Width of the table on the screen. */
    var available by mutableIntStateOf(0)

    override val starts: IntArray by derivedStateOf {
        val own = columns.map { with(density) { (state.widths[it.key] ?: it.width).coerceAtLeast(it.minWidth).toPx() } }
        // The checkboxes do not grow.
        val fixed = if (hasSelect) own[0] else 0f
        val sum = own.sum() - fixed
        // Until someone has chosen a width, the columns fill the table.
        val factor = if (state.widths.isEmpty() && sum > 0f && sum + fixed < available) (available - fixed) / sum else 1f
        var end = 0f
        var before = 0
        IntArray(own.size) { i ->
            end += if (columns[i].isSelect) own[i] else own[i] * factor
            val next = end.roundToInt()
            (next - before).also { before = next }
        }.toStarts()
    }

    private val hasSelect get() = columns.firstOrNull()?.isSelect == true

    override val pinned: Int by derivedStateOf {
        // The checkboxes stay beside the first column.
        val count = if (hasSelect) 2 else 1
        // On a narrow screen a wide first column would leave no room for the others.
        if (pinFirst && columns.size >= count && available - starts[count] >= with(density) { 96.dp.roundToPx() }) count else 0
    }

    /** Width of the rows. */
    val width: Int get() = maxOf(starts.last(), available)

    val overflows: Boolean by derivedStateOf { starts.last() > available }

    /** The columns on the screen, apart from the pinned one. A table can have many more. */
    val visible: IntRange by derivedStateOf {
        val from = horizontal.value + pinnedWidth
        val to = horizontal.value + available
        val first = (pinned until columns.size).firstOrNull { starts[it + 1] > from } ?: columns.size
        val last = (first until columns.size).lastOrNull { starts[it] < to } ?: (first - 1)
        first..last
    }

    /** The column at a distance from the start of the rows. */
    fun columnAt(x: Float): Int {
        val at = if (x - horizontal.value < pinnedWidth) x - horizontal.value else x
        return (0 until columns.size).lastOrNull { starts[it] <= at } ?: 0
    }

    /** Where the end of a column is drawn, from the start of the rows. */
    fun endOf(column: Int): Int = starts[column + 1] + if (column < pinned) horizontal.value else 0

    /** The column whose end is near [x], for dragging it. */
    fun edgeAt(x: Float, reach: Float): Int? = columns.indices
        .filter { columns[it].resizable && (it < pinned || endOf(it) - horizontal.value > pinnedWidth) }
        .minByOrNull { distance(it, x) }
        ?.takeIf { distance(it, x) <= reach }

    private fun distance(column: Int, x: Float) = abs(endOf(column) - x)

    /** Gives a column a width in pixels and leaves the others as they are. */
    fun resize(column: Int, width: Float) = with(density) {
        freeze()
        val info = columns[column]
        state.widths[info.key] = width.toDp().coerceAtLeast(info.minWidth)
    }

    fun resizeBy(column: Int, change: Dp) = with(density) { resize(column, starts[column + 1] - starts[column] + change.toPx()) }

    fun reset(column: Int) {
        freeze()
        state.widths[columns[column].key] = columns[column].width
    }

    private fun freeze() = with(density) {
        val now = starts
        columns.forEachIndexed { i, column ->
            if (!column.isSelect && column.key !in state.widths) state.widths[column.key] = (now[i + 1] - now[i]).toDp()
        }
    }

    /** How far to scroll sideways to see all of a column, or null when it is on the screen. */
    fun scrollFor(column: Int): Int? {
        if (column < pinned) return null
        val now = horizontal.value
        return when {
            starts[column] < now + pinnedWidth -> starts[column] - pinnedWidth
            starts[column + 1] > now + available -> minOf(starts[column + 1] - available, starts[column] - pinnedWidth)
            else -> null
        }
    }
}
