package dev.kui.components.datatable

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What a [KuiDataTable] remembers by itself: how far it is scrolled, the widths that someone has
 * chosen, and the cell that the arrow keys start from. The rows, their order, and what is selected
 * belong to the caller.
 */
@Stable
class KuiDataTableState internal constructor(
    internal val vertical: LazyListState,
    internal val horizontal: ScrollState,
) {
    constructor() : this(LazyListState(), ScrollState(0))

    /**
     * Widths that differ from those of the columns, by the key of the column. Read it to save them,
     * and write it to restore them. After someone drags one column, it has all of them, so that the
     * others stay as they are.
     */
    val widths: MutableMap<String, Dp> = mutableStateMapOf()

    /** The first row that is not completely above the table or below its header. */
    val firstVisibleRow: Int by derivedStateOf {
        val row = vertical.layoutInfo.visibleItemsInfo.firstOrNull { it.index > 0 && it.offset + it.size > headerHeight }
        (row?.index ?: 1) - 1
    }

    /** Scrolls so that [row] is the first one below the header. */
    suspend fun scrollToRow(row: Int) {
        vertical.scrollToItem(row + 1, -headerHeight)
    }

    /** The cell for the arrow keys. Row -1 is the header. */
    internal var active by mutableStateOf(CellAddress(0, 0))
    internal var headerHeight by mutableIntStateOf(0)

    /** Key of the row that Shift selects from. */
    internal var anchor: Any? = null

    /** Scrolls by as little as possible to show a row, below the header and above the horizontal scrollbar. */
    internal suspend fun showRow(row: Int, coveredBottom: Int) {
        if (row < 0) return
        val item = row + 1
        repeat(3) {
            val info = vertical.layoutInfo
            val end = info.viewportEndOffset - info.afterContentPadding.coerceAtLeast(coveredBottom)
            val visible = info.visibleItemsInfo.firstOrNull { it.index == item }
            when {
                visible == null -> {
                    val rows = info.visibleItemsInfo.filter { it.index > 0 }
                    val above = rows.isEmpty() || item < rows.first().index
                    val height = rows.lastOrNull()?.size ?: 0
                    // Just out of sight at the bottom: the row comes in at the bottom, not at the top.
                    vertical.scrollToItem(item, if (above) -headerHeight else -(end - height))
                }
                visible.offset < headerHeight -> vertical.scrollBy((visible.offset - headerHeight).toFloat())
                visible.offset + visible.size > end -> vertical.scrollBy((visible.offset + visible.size - end).toFloat())
                else -> return
            }
        }
    }

    companion object {
        /** Keeps the scroll position and the widths. */
        val Saver: Saver<KuiDataTableState, *> = listSaver(
            save = { state ->
                listOf<Any>(state.vertical.firstVisibleItemIndex, state.vertical.firstVisibleItemScrollOffset, state.horizontal.value) +
                    state.widths.flatMap { listOf(it.key, it.value.value) }
            },
            restore = { saved ->
                KuiDataTableState(LazyListState(saved[0] as Int, saved[1] as Int), ScrollState(saved[2] as Int)).apply {
                    saved.drop(3).chunked(2).forEach { (key, width) -> widths[key as String] = (width as Float).dp }
                }
            },
        )
    }
}

internal data class CellAddress(val row: Int, val column: Int)

/** Remembers the state of a [KuiDataTable], also when an Android activity is created again. */
@Composable
fun rememberKuiDataTableState(): KuiDataTableState = rememberSaveable(saver = KuiDataTableState.Saver) { KuiDataTableState() }
