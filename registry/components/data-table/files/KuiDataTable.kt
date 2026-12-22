package dev.kui.components.datatable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import dev.kui.components.scrollarea.KuiScrollbar
import dev.kui.components.scrollarea.KuiScrollbarThickness
import dev.kui.components.scrollarea.kuiScrollPointer
import dev.kui.components.scrollarea.rememberKuiScrollPointer
import dev.kui.theme.LocalKuiColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * A table for many rows: only those on the screen exist. The header stays on top, columns can be
 * sorted and dragged to another width, and the arrow keys move from cell to cell.
 *
 * ```
 * var sort by remember { mutableStateOf<KuiDataTableSort?>(null) }
 * val columns = remember {
 *     listOf(
 *         KuiDataTableColumn<Order>("number", "Order", sortable = true) { it.number },
 *         KuiDataTableColumn<Order>("total", "Total", align = Alignment.End, sortable = true) { it.total.toString() },
 *     )
 * }
 * val sorted = remember(orders, sort) {
 *     val by: Comparator<Order> = if (sort?.column == "total") compareBy { it.total } else compareBy { it.number }
 *     orders.sortedWith(if (sort?.descending == true) by.reversed() else by)
 * }
 *
 * KuiDataTable(
 *     rows = sorted,
 *     columns = columns,
 *     rowKey = { it.number },
 *     modifier = Modifier.height(400.dp),
 *     sort = sort,
 *     onSortChange = { sort = it },
 * )
 * ```
 *
 * The table changes nothing in your data. It says what someone asked for, and draws the [rows] in the
 * order they are in, so they can come from memory, a database, or a server.
 *
 * It needs a limited height. The whole table is one stop for the Tab key.
 *
 * @param rows the rows in the order to draw them.
 * @param columns the columns. Keep them in a `remember`, or every row is drawn again each time.
 * @param rowKey identifies a row. On Android it has to be something a `Bundle` can hold, such as a
 *   string or a number.
 * @param modifier applied to the table.
 * @param state scroll position and widths of the columns.
 * @param sort the order that [rows] are in, shown in the header.
 * @param onSortChange called when a header is clicked, first for ascending, then for descending, and
 *   then with null for no order.
 * @param onOpen called when a row is clicked, or with Enter.
 * @param pinFirstColumn keeps the first column in place while the others scroll sideways, unless that
 *   would leave less than 96dp for them.
 * @param striped shades every second row.
 * @param color background of the table. The header has to cover the rows below it, so set this to the
 *   color of the card or page around the table.
 * @param labels words for accessibility services.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T, K : Any> KuiDataTable(
    rows: List<T>,
    columns: List<KuiDataTableColumn<T>>,
    rowKey: (T) -> K,
    modifier: Modifier = Modifier,
    state: KuiDataTableState = rememberKuiDataTableState(),
    sort: KuiDataTableSort? = null,
    onSortChange: ((KuiDataTableSort?) -> Unit)? = null,
    onOpen: ((T) -> Unit)? = null,
    pinFirstColumn: Boolean = false,
    striped: Boolean = false,
    color: Color = LocalKuiColors.current.background,
    labels: KuiDataTableLabels = KuiDataTableLabels(),
) {
    val grid = remember(state) { DataTableGrid(state) }
    grid.columns = columns
    grid.pinFirst = pinFirstColumn
    grid.density = LocalDensity.current

    val scope = rememberCoroutineScope()
    val pointer = rememberKuiScrollPointer()
    val touch by pointer
    val focus = remember { FocusRequester() }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    // Someone who clicks knows where they are, so the ring waits for a key.
    var byKeyboard by remember { mutableStateOf(true) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    fun requestSort(column: Int) {
        val key = columns.getOrNull(column)?.takeIf { it.sortable }?.key ?: return
        onSortChange?.invoke(
            when {
                sort?.column != key -> KuiDataTableSort(key)
                !sort.descending -> KuiDataTableSort(key, descending = true)
                else -> null
            },
        )
    }

    val style = remember(state, grid, color, striped) { DataTableStyle(state, grid, color, striped) }
    val actions = remember(state) { DataTableActions<T>() }
    actions.sort = ::requestSort
    actions.sortable = onSortChange != null
    actions.open = onOpen
    actions.press = { row, column ->
        byKeyboard = false
        state.active = CellAddress(row, column)
        focus.requestFocus()
    }

    fun onKey(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown || columns.isEmpty()) return false
        val from = CellAddress(state.active.row.coerceIn(-1, rows.lastIndex), state.active.column.coerceIn(columns.indices))
        val page = (state.vertical.layoutInfo.visibleItemsInfo.size - 2).coerceAtLeast(1)
        val command = event.isCtrlPressed || event.isMetaPressed
        // Column widths belong to the header.
        if (from.row == -1 && event.isShiftPressed && (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)) {
            if (columns[from.column].resizable) grid.resizeBy(from.column, if ((event.key == Key.DirectionRight) != rtl) 16.dp else (-16).dp)
            byKeyboard = true
            return true
        }
        val to = when (event.key) {
            Key.DirectionUp -> from.copy(row = from.row - 1)
            Key.DirectionDown -> from.copy(row = from.row + 1)
            Key.DirectionLeft -> from.copy(column = from.column + if (rtl) 1 else -1)
            Key.DirectionRight -> from.copy(column = from.column + if (rtl) -1 else 1)
            Key.PageUp -> from.copy(row = (from.row - page).coerceAtLeast(0))
            Key.PageDown -> from.copy(row = from.row + page)
            Key.MoveHome -> CellAddress(if (command) 0 else from.row, 0)
            Key.MoveEnd -> CellAddress(if (command) rows.lastIndex else from.row, columns.lastIndex)
            Key.Enter, Key.NumPadEnter -> {
                if (from.row == -1) requestSort(from.column) else (onOpen ?: return false).invoke(rows[from.row])
                return true
            }
            Key.Spacebar -> {
                if (from.row != -1) return false
                requestSort(from.column)
                return true
            }
            else -> return false
        }
        byKeyboard = true
        state.active = CellAddress(to.row.coerceIn(-1, rows.lastIndex), to.column.coerceIn(columns.indices))
        scope.show(state, grid)
        return true
    }
    actions.key = ::onKey
    style.showsFocus = focused && byKeyboard

    Box(
        modifier
            .fillMaxWidth()
            .semantics {
                // The words come from the table, so there is nothing to translate.
                if (focused) stateDescription = describe(rows, columns, state.active)
            }
            .kuiScrollPointer(pointer)
            .onKeyEvent { actions.key(it) }
            .focusRequester(focus)
            .focusable(interactionSource = source)
            .background(color),
    ) {
        LazyColumn(
            state = state.vertical,
            modifier = Modifier
                .layout { measurable, constraints ->
                    grid.available = constraints.maxWidth
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                .horizontalScroll(state.horizontal)
                .layout { measurable, constraints ->
                    val width = grid.width
                    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                    layout(width, placeable.height) { placeable.place(0, 0) }
                }
                // Instead of the one of the list, which has a single column.
                .semantics { collectionInfo = CollectionInfo(rowCount = rows.size + 1, columnCount = columns.size) },
            contentPadding = PaddingValues(bottom = if (grid.overflows) KuiScrollbarThickness else 0.dp),
        ) {
            stickyHeader(contentType = HeaderType) { DataTableHeader(style, columns, sort, actions, touch, labels) }
            items(count = rows.size, key = { rowKey(rows[it]) }, contentType = { RowType }) { index ->
                DataTableRow(style, rows[index], index, columns, actions, isLast = index == rows.lastIndex)
            }
        }
        Box(Modifier.matchParentSize()) {
            KuiScrollbar(
                state = state.vertical,
                orientation = Orientation.Vertical,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    // Beside the rows, not beside the header or the other bar.
                    .layout { measurable, constraints ->
                        val top = state.headerHeight
                        val bottom = if (grid.overflows) KuiScrollbarThickness.roundToPx() else 0
                        val bar = measurable.measure(constraints.offset(vertical = -top - bottom))
                        layout(bar.width, constraints.maxHeight) { bar.place(0, top) }
                    }
                    .fillMaxHeight(),
                touch = touch,
            )
            KuiScrollbar(
                state = state.horizontal,
                orientation = Orientation.Horizontal,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                touch = touch,
            )
        }
    }

    val sorted = remember(state) { arrayOf(sort) }
    SideEffect {
        // The list would follow the row that was on top to its new place. Someone who sorts wants to see
        // what is here now.
        if (sorted[0] != sort) {
            sorted[0] = sort
            state.vertical.requestScrollToItem(state.vertical.firstVisibleItemIndex, state.vertical.firstVisibleItemScrollOffset)
        }
        // Rows can disappear below the arrow keys, for example with a filter.
        val last = CellAddress(rows.lastIndex, columns.lastIndex.coerceAtLeast(0))
        if (state.active.row > last.row || state.active.column > last.column) {
            state.active = CellAddress(minOf(state.active.row, last.row), minOf(state.active.column, last.column))
        }
    }
}

private const val HeaderType = "header"
private const val RowType = "row"

/** Undispatched, so that the list has moved before the next frame, however fast a key repeats. */
private fun CoroutineScope.show(state: KuiDataTableState, grid: DataTableGrid) {
    val (row, column) = state.active
    launch(start = CoroutineStart.UNDISPATCHED) {
        grid.scrollFor(column)?.let { state.horizontal.scrollTo(it) }
        state.showRow(row, coveredBottom = if (grid.overflows) with(grid.density) { KuiScrollbarThickness.roundToPx() } else 0)
    }
}

private fun <T> describe(rows: List<T>, columns: List<KuiDataTableColumn<T>>, active: CellAddress): String {
    val column = columns.getOrNull(active.column) ?: return ""
    val row = rows.getOrNull(active.row) ?: return column.title
    return "${column.title}: ${column.text(row)}"
}
