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
 * @property text what the cell says: it is drawn without [cell], and read by accessibility services.
 *   Keep it cheap, it runs while scrolling.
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

/**
 * The order of the rows in a [KuiDataTable].
 *
 * @property column key of the column that the rows are sorted by.
 * @property descending whether the largest is first.
 */
@Immutable
data class KuiDataTableSort(val column: String, val descending: Boolean = false)

/**
 * Words that only accessibility services say, for apps in other languages.
 *
 * @property ascending state of a header when its smallest value is first.
 * @property descending state of a header when its largest value is first.
 */
@Immutable
data class KuiDataTableLabels(
    val ascending: String = "Sorted ascending",
    val descending: String = "Sorted descending",
)
