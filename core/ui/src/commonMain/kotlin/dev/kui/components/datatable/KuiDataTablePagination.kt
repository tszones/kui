package dev.kui.components.datatable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography

/**
 * Buttons to go through the pages of a [KuiDataTable]. The caller cuts the rows into pages:
 *
 * ```
 * var page by remember { mutableStateOf(0) }
 *
 * KuiDataTable(rows = orders.drop(page * 50).take(50), ...)
 * KuiDataTablePagination(page, pageCount = (orders.size + 49) / 50, onPageChange = { page = it })
 * ```
 *
 * Use it when a server sends the rows page by page. For rows that are already there, scrolling is
 * easier, and the table draws only those on the screen anyway.
 *
 * @param page the page that is shown. The first one is 0.
 * @param pageCount how many pages there are.
 * @param onPageChange called with the page to show.
 * @param modifier applied to the row with the buttons.
 * @param labels words on the screen and for accessibility services.
 */
@Composable
fun KuiDataTablePagination(
    page: Int,
    pageCount: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labels: KuiDataTablePaginationLabels = KuiDataTablePaginationLabels(),
) {
    val spacing = LocalKuiSpacing.current
    val last = (pageCount - 1).coerceAtLeast(0)

    @Composable
    fun Button(name: String, to: Int, enabled: Boolean, forward: Boolean, bar: Boolean) {
        KuiIconButton(name, { onPageChange(to) }, variant = KuiIconButtonVariant.Outline, enabled = enabled) { Chevron(forward, bar) }
    }

    Row(modifier, Arrangement.spacedBy(spacing.sm), Alignment.CenterVertically) {
        Button(labels.first, 0, enabled = page > 0, forward = false, bar = true)
        Button(labels.previous, page - 1, enabled = page > 0, forward = false, bar = false)
        BasicText(
            text = labels.page(page + 1, last + 1),
            modifier = Modifier.padding(horizontal = spacing.xs).semantics { liveRegion = LiveRegionMode.Polite },
            style = LocalKuiTypography.current.label.copy(color = LocalKuiColors.current.foreground),
        )
        Button(labels.next, page + 1, enabled = page < last, forward = true, bar = false)
        Button(labels.last, last, enabled = page < last, forward = true, bar = true)
    }
}

/**
 * Words of a [KuiDataTablePagination], for apps in other languages.
 *
 * @property page text between the buttons, for example "Page 2 of 10".
 */
@Immutable
class KuiDataTablePaginationLabels(
    val first: String = "First page",
    val previous: String = "Previous page",
    val next: String = "Next page",
    val last: String = "Last page",
    val page: (page: Int, pageCount: Int) -> String = { page, pageCount -> "Page $page of $pageCount" },
)

/** An arrow, with a bar at its tip for the first and the last page. */
@Composable
private fun Chevron(forward: Boolean, bar: Boolean) {
    val color = LocalKuiContentColor.current
    Canvas(Modifier.size(16.dp)) {
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(scaleX = if (forward == (layoutDirection == LayoutDirection.Ltr)) 1f else -1f, scaleY = 1f) {
            val shift = if (bar) -1.5f else 0f
            val path = Path().apply {
                moveTo((6f + shift).dp.toPx(), 4.dp.toPx())
                lineTo((10f + shift).dp.toPx(), 8.dp.toPx())
                lineTo((6f + shift).dp.toPx(), 12.dp.toPx())
                if (bar) {
                    moveTo(11.5.dp.toPx(), 4.dp.toPx())
                    lineTo(11.5.dp.toPx(), 12.dp.toPx())
                }
            }
            drawPath(path, color, style = stroke)
        }
    }
}
