package dev.kui.components.item

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import dev.kui.components.surface.KuiSurface
import dev.kui.theme.LocalKuiColors

/**
 * Framed list of [KuiItem] rows with a line between them, like a section of a settings screen.
 *
 * ```
 * KuiItemGroup {
 *     KuiItem(onClick = { ... }, trailing = { KuiItemChevron() }) { KuiItemTitle("Account") }
 *     KuiItem(onClick = { ... }, trailing = { KuiItemChevron() }) { KuiItemTitle("Privacy") }
 * }
 * ```
 *
 * The group draws the lines itself: a row that is left out, or that has no height yet while it
 * animates in, gets none.
 *
 * All rows are laid out at once. For a long list, put [KuiItem] rows in a `LazyColumn` with a
 * `KuiSeparator` between them. For a choice, pass `Modifier.selectableGroup()`, so that
 * accessibility services read the position of each row.
 *
 * @param modifier applied to the frame.
 * @param content the rows, stacked.
 */
@Composable
fun KuiItemGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val lineColor = LocalKuiColors.current.border
    var lines by remember { mutableStateOf(emptyList<Int>()) }

    KuiSurface(modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalKuiItemInGroup provides true) {
            Layout(
                content = content,
                modifier = Modifier.drawBehind {
                    lines.forEach { y ->
                        drawRect(lineColor, Offset(0f, y.toFloat()), Size(size.width, 1.dp.roundToPx().toFloat()))
                    }
                },
            ) { measurables, constraints ->
                val lineHeight = 1.dp.roundToPx()
                val rows = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
                val tops = IntArray(rows.size)
                val newLines = mutableListOf<Int>()
                var y = 0
                rows.forEachIndexed { index, row ->
                    if (row.height > 0 && y > 0) {
                        newLines += y
                        y += lineHeight
                    }
                    tops[index] = y
                    y += row.height
                }
                lines = newLines
                layout(constraints.constrainWidth(rows.maxOfOrNull { it.width } ?: 0), constraints.constrainHeight(y)) {
                    rows.forEachIndexed { index, row -> row.placeRelative(0, tops[index]) }
                }
            }
        }
    }
}
