package dev.kui.components.datatable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One column of a [KuiDataTable] with rows of the type [T].
 *
 * @property key identifies the column in [KuiDataTableSort] and for its width. Keep it the same when
 *   the title is translated.
 * @property title name of the column, in the header and for accessibility services.
 * @property width width at first. When the columns do not fill the table, all of them grow by the same
 *   factor, until someone changes a width.
 * @property minWidth how narrow the column can be made.
 * @property align where the header and the cells go. Numbers are easier to compare at the end.
 * @property sortable whether a click on the header asks for another order.
 * @property resizable whether the end of the header can be dragged.
 * @property cell draws the cell. Without it, [text] is drawn on one line. Rows are easier to scan and
 *   faster to scroll when all of them have the same height.
 * @property text what the cell says: it is drawn without [cell], read by accessibility services, and
 *   copied. Keep it cheap, it runs while scrolling.
 */
@Immutable
class KuiDataTableColumn<T>(
    val key: String,
    val title: String,
    val width: Dp = 160.dp,
    val minWidth: Dp = 56.dp,
    val align: Alignment.Horizontal = Alignment.Start,
    val sortable: Boolean = false,
    val resizable: Boolean = true,
    val cell: (@Composable (T) -> Unit)? = null,
    val text: (T) -> String,
)

/** The column with the checkboxes, which the table adds by itself. */
internal fun <T> selectColumn() = KuiDataTableColumn<T>(SelectKey, "", 40.dp, minWidth = 40.dp, resizable = false, text = { "" })

internal val KuiDataTableColumn<*>.isSelect: Boolean get() = key == SelectKey

private const val SelectKey = "kui:select"

/**
 * The order of the rows in a [KuiDataTable].
 *
 * @property column key of the column that the rows are sorted by.
 * @property descending whether the largest is first.
 */
@Immutable
data class KuiDataTableSort(val column: String, val descending: Boolean = false)

/**
 * What a spreadsheet understands when it is pasted: one line for each row, and a tab between the cells.
 * The table copies this with Ctrl+C or Cmd+C. Use it for a "Copy" button, which phones need.
 */
fun <T> kuiDataTableText(rows: List<T>, columns: List<KuiDataTableColumn<T>>): String =
    rows.joinToString("\n") { row ->
        columns.joinToString("\t") { column ->
            val text = column.text(row)
            // Otherwise a line break in a cell would start a new row.
            if (text.any { it == '\t' || it == '\n' || it == '\r' || it == '"' }) "\"" + text.replace("\"", "\"\"") + "\"" else text
        }
    }

/**
 * Words that only accessibility services say, for apps in other languages.
 *
 * @property ascending state of a header when its smallest value is first.
 * @property descending state of a header when its largest value is first.
 * @property selectAll name of the checkbox in the header.
 * @property selectRow name of the checkbox in a row, before the text of the first column.
 * @property selected said for the cell of the arrow keys when its row is selected.
 * @property loading what the table is while it waits for rows.
 */
@Immutable
data class KuiDataTableLabels(
    val ascending: String = "Sorted ascending",
    val descending: String = "Sorted descending",
    val selectAll: String = "Select all rows",
    val selectRow: String = "Select row",
    val selected: String = "Selected",
    val loading: String = "Loading rows",
)
