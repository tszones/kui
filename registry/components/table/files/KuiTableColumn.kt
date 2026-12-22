package dev.kui.components.table

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One column of a [KuiTable].
 *
 * @property title name of the column, in the header. Screen readers use it too, so give a column of
 *   buttons or checkboxes a title as well and draw it with [header].
 * @property width how wide the column is.
 * @property align where the content of the header and the cells goes. Numbers are easier to compare
 *   at the end.
 * @property header drawn instead of the title, for example a checkbox. An empty function leaves the
 *   place blank.
 */
@Immutable
class KuiTableColumn(
    val title: String,
    val width: KuiTableWidth = KuiTableWidth.Content(),
    val align: Alignment.Horizontal = Alignment.Start,
    val header: (@Composable () -> Unit)? = null,
)

/** How wide a column of a [KuiTable] is. */
@Immutable
sealed interface KuiTableWidth {
    /**
     * As wide as its widest cell, up to [max], where text wraps. When no column has a [Share], these
     * grow until the table fills the width.
     */
    data class Content(val max: Dp = 320.dp) : KuiTableWidth

    /**
     * A share of the space that the other columns leave, by [weight], but at least [min]. Text wraps.
     */
    data class Share(val weight: Float = 1f, val min: Dp = 128.dp) : KuiTableWidth

    /** Always this wide. */
    data class Fixed(val width: Dp) : KuiTableWidth
}
