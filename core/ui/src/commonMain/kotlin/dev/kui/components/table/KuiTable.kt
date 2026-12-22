package dev.kui.components.table

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import dev.kui.components.scrollarea.KuiScrollbar
import dev.kui.components.scrollarea.KuiScrollbarThickness
import dev.kui.components.scrollarea.kuiScrollPointer
import dev.kui.components.scrollarea.rememberKuiScrollPointer
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState

/**
 * Rows and columns, with a header, lines between the rows, and an optional footer.
 *
 * ```
 * KuiTable(
 *     columns = listOf(
 *         KuiTableColumn("Invoice"),
 *         KuiTableColumn("Method", KuiTableWidth.Share()),
 *         KuiTableColumn("Amount", align = Alignment.End),
 *     ),
 * ) {
 *     for (invoice in invoices) {
 *         row {
 *             cell(invoice.number)
 *             cell(invoice.method)
 *             cell(invoice.amount)
 *         }
 *     }
 *     footer {
 *         cell("Total", span = 2)
 *         cell(total)
 *     }
 * }
 * ```
 *
 * It fills the width. When the columns need more than that, it scrolls sideways. All rows are laid
 * out at once so that columns can be as wide as their content; for hundreds of rows, use a data table.
 *
 * Accessibility services get the row and column of every cell. Give the table a name with
 * `Modifier.semantics { contentDescription = "Invoices" }`.
 *
 * @param columns the columns with their titles, widths, and alignment.
 * @param modifier applied to the table.
 * @param striped shades every second row.
 * @param pinFirstColumn keeps the first column in place while the others scroll sideways. When it
 *   would leave less than 96dp for them, it scrolls too.
 * @param color background of the table. What stays in place while the rest scrolls has to cover it,
 *   so set this to the color of the card or page around the table.
 * @param verticalState pass a state to keep the header in place while the rows scroll below it. The
 *   table then needs a limited height. Without one, it is as high as its rows.
 * @param horizontalState how far the columns are scrolled.
 * @param content calls [KuiTableScope.row] and [KuiTableScope.footer].
 */
@Composable
fun KuiTable(
    columns: List<KuiTableColumn>,
    modifier: Modifier = Modifier,
    striped: Boolean = false,
    pinFirstColumn: Boolean = false,
    color: Color = LocalKuiColors.current.background,
    verticalState: ScrollState? = null,
    horizontalState: ScrollState = rememberScrollState(),
    content: KuiTableScope.() -> Unit,
) {
    val table = TableContent().apply(content)
    val grid = remember(horizontalState) { KuiMeasuredGrid(horizontalState) }
    val style = TableStyle(grid, columns, color)
    val pointer = rememberKuiScrollPointer()

    Box(
        modifier
            .semantics { collectionInfo = CollectionInfo(rowCount = 1 + table.rows.size + table.footers.size, columnCount = columns.size) }
            .kuiScrollPointer(pointer)
            .background(color),
        propagateMinConstraints = true,
    ) {
        Layout(
            contents = listOf<@Composable () -> Unit>(
                {
                    val cells = columns.map { column ->
                        TableCell(1, { if (column.header != null) column.header.invoke() else TableText(column.title, column.align) })
                    }
                    TableRow(style, RowData(cells = cells), index = 0, isHeader = true, line = true)
                },
                {
                    table.rows.forEachIndexed { i, row ->
                        key(row.key ?: i) {
                            TableRow(
                                style = style,
                                row = row,
                                index = 1 + i,
                                striped = striped && i % 2 == 1,
                                line = i < table.rows.lastIndex || table.footers.isNotEmpty(),
                            )
                        }
                    }
                },
                {
                    table.footers.forEachIndexed { i, row ->
                        TableRow(style, row, index = 1 + table.rows.size + i, isFooter = true, line = i < table.footers.lastIndex)
                    }
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (verticalState != null) Modifier.verticalScroll(verticalState) else Modifier)
                .horizontalScroll(horizontalState),
            measurePolicy = KuiTablePolicy(grid, columns.map { it.width }, pinFirstColumn, verticalState, KuiScrollbarThickness),
        )
        Box(Modifier.matchParentSize()) {
            val touch by pointer
            if (verticalState != null) {
                KuiScrollbar(
                    state = verticalState,
                    orientation = Orientation.Vertical,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        // Beside the rows, not beside the header.
                        .layout { measurable, constraints ->
                            val top = grid.coveredTop
                            val bar = measurable.measure(constraints.offset(vertical = -top))
                            layout(bar.width, bar.height + top) { bar.place(0, top) }
                        }
                        .fillMaxHeight(),
                    touch = touch,
                )
            }
            KuiScrollbar(
                state = horizontalState,
                orientation = Orientation.Horizontal,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                touch = touch,
            )
        }
    }
}

/** The rows of a [KuiTable], from top to bottom. */
interface KuiTableScope {
    /**
     * One row.
     *
     * With [onClick], the whole row is one button, or one choice when [selected] is not null.
     * Accessibility services then read it as one item. Buttons and checkboxes in it stay separate.
     *
     * @param key identifies the row when rows are added, removed, or sorted. Without it, its place does.
     * @param selected whether the row is selected, or null when rows cannot be selected.
     * @param onClick called on click, Enter, or Space.
     * @param enabled when false, a row with [onClick] is dimmed and ignores input.
     * @param modifier applied to the row.
     * @param cells calls [KuiTableRowScope.cell] for each column.
     */
    fun row(
        key: Any? = null,
        selected: Boolean? = null,
        onClick: (() -> Unit)? = null,
        enabled: Boolean = true,
        modifier: Modifier = Modifier,
        cells: KuiTableRowScope.() -> Unit,
    )

    /** A row below all others, such as a total. */
    fun footer(cells: KuiTableRowScope.() -> Unit)
}

/** The cells of one row, in the order of the columns. */
interface KuiTableRowScope {
    /** A cell with any content. It is placed like its column says. [span] is how many columns it covers. */
    fun cell(span: Int = 1, content: @Composable () -> Unit)

    /** A cell with text. It wraps in a column that is not wide enough, up to [maxLines]. */
    fun cell(text: String, span: Int = 1, color: Color = Color.Unspecified, maxLines: Int = Int.MAX_VALUE)
}

private class TableCell(val span: Int, val content: (@Composable () -> Unit)? = null, val text: String = "", val color: Color = Color.Unspecified, val maxLines: Int = 1)

private class RowData(
    val key: Any? = null,
    val selected: Boolean? = null,
    val onClick: (() -> Unit)? = null,
    val enabled: Boolean = true,
    val modifier: Modifier = Modifier,
    val cells: List<TableCell>,
)

private class TableContent : KuiTableScope {
    val rows = mutableListOf<RowData>()
    val footers = mutableListOf<RowData>()

    override fun row(
        key: Any?,
        selected: Boolean?,
        onClick: (() -> Unit)?,
        enabled: Boolean,
        modifier: Modifier,
        cells: KuiTableRowScope.() -> Unit,
    ) {
        rows += RowData(key, selected, onClick, enabled, modifier, RowContent().apply(cells).cells)
    }

    override fun footer(cells: KuiTableRowScope.() -> Unit) {
        footers += RowData(cells = RowContent().apply(cells).cells)
    }
}

private class RowContent : KuiTableRowScope {
    val cells = mutableListOf<TableCell>()

    override fun cell(span: Int, content: @Composable () -> Unit) {
        cells += TableCell(span, content)
    }

    override fun cell(text: String, span: Int, color: Color, maxLines: Int) {
        cells += TableCell(span, text = text, color = color, maxLines = maxLines)
    }
}

private class TableStyle(val grid: KuiTableGrid, val columns: List<KuiTableColumn>, val color: Color)

@Composable
private fun TableRow(
    style: TableStyle,
    row: RowData,
    index: Int,
    striped: Boolean = false,
    isHeader: Boolean = false,
    isFooter: Boolean = false,
    line: Boolean,
) {
    val colors = LocalKuiColors.current
    val typography = LocalKuiTypography.current
    val sizes = LocalKuiControlSizes.current
    val spacing = LocalKuiSpacing.current
    val grid = style.grid
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()
    val active = row.onClick != null && row.enabled
    val selected = row.selected == true

    val tint = animateColorAsState(
        targetValue = when {
            selected || active && pressed -> colors.accent
            active && hovered -> colors.accent.copy(alpha = colors.accent.alpha * if (striped) 0.75f else 0.5f)
            striped || isFooter -> colors.muted.copy(alpha = colors.muted.alpha * 0.5f)
            // Not Color.Transparent, which is black: the row would darken on its way to the accent.
            else -> colors.accent.copy(alpha = 0f)
        },
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-table-row",
    )
    val interaction = when {
        row.onClick == null -> Modifier
        row.selected == null -> Modifier.clickable(source, indication = null, enabled = row.enabled, role = Role.Button, onClick = row.onClick)
        else -> Modifier.selectable(row.selected, source, indication = null, enabled = row.enabled, onClick = row.onClick)
    }
    val place = remember(style.columns.size) { KuiTableRowPlace(style.columns.size) }
    val ringRadius = LocalKuiRadius.current.sm

    CompositionLocalProvider(LocalKuiContentColor provides if (selected) colors.accentForeground else colors.foreground) {
        Layout(
            content = {
                var column = 0
                for (cell in row.cells) {
                    if (column >= style.columns.size) break
                    val at = column
                    val span = cell.span.coerceIn(1, style.columns.size - at)
                    column += span
                    val info = style.columns[at]
                    val cellPlace = remember(at, span) { KuiTableCellPlace(at, span) }
                    Box(
                        modifier = cellPlace
                            // The text and its place are one node, unless the row is one item.
                            .semantics(mergeDescendants = row.onClick == null) {
                                collectionItemInfo = CollectionItemInfo(index, 1, at, span)
                                if (isHeader) {
                                    heading()
                                    if (info.header != null) contentDescription = info.title
                                }
                                if (row.selected != null && row.onClick == null) this.selected = row.selected
                            }
                            .kuiTableIntoView(grid, cellPlace)
                            .drawBehind { if (cellPlace.pinned) drawPinned(cellPlace, grid, style.color, tint, colors.border, line) }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        contentAlignment = CenteredVertically(info.align),
                    ) {
                        val text = if (isHeader || isFooter) typography.label else typography.body
                        CompositionLocalProvider(LocalTableText provides text) {
                            if (cell.content != null) cell.content.invoke() else TableText(cell.text, info.align, cell.color, cell.maxLines)
                        }
                    }
                }
            },
            modifier = place
                .then(row.modifier)
                .alpha(if (row.enabled) 1f else 0.5f)
                .then(
                    if (row.onClick != null) {
                        Modifier.semantics { collectionItemInfo = CollectionItemInfo(index, 1, 0, style.columns.size) }
                    } else {
                        Modifier
                    },
                )
                .kuiTableIntoView(grid)
                .then(interaction)
                .drawWithContent {
                    if (isHeader) drawRect(style.color)
                    drawRect(tint.value)
                    if (line) drawLine(colors.border)
                    drawContent()
                    if (focusVisible && active) drawRing(grid, colors.ring, CornerRadius(ringRadius.toPx()))
                },
            measurePolicy = KuiTableRowPolicy(grid, minHeight = sizes.medium + spacing.xs, place = place),
        )
    }
}

/** Covers what scrolls below a cell that stays in place, over the whole height of its row. */
private fun DrawScope.drawPinned(cell: KuiTableCellPlace, grid: KuiTableGrid, color: Color, tint: State<Color>, border: Color, line: Boolean) {
    val top = Offset(0f, -cell.top.toFloat())
    val area = Size(size.width, cell.rowHeight.toFloat())
    drawRect(color, top, area)
    drawRect(tint.value, top, area)
    val width = 1.dp.toPx()
    if (line) drawRect(border, Offset(0f, top.y + area.height - width), Size(area.width, width))
    // Only while something is below it.
    if (cell.column + cell.span == grid.pinned && grid.horizontal.value > 0) {
        drawRect(border, Offset(if (layoutDirection == LayoutDirection.Rtl) 0f else area.width - width, top.y), Size(width, area.height))
    }
}

private fun DrawScope.drawLine(color: Color) {
    val width = 1.dp.toPx()
    drawRect(color, Offset(0f, size.height - width), Size(size.width, width))
}

/** Around the part of the row that is visible, inside of it, because the table clips what is outside. */
private fun DrawScope.drawRing(grid: KuiTableGrid, color: Color, radius: CornerRadius) {
    val inset = 2.dp.toPx()
    val width = grid.horizontal.viewportSize.toFloat().coerceIn(0f, size.width)
    val scrolled = grid.horizontal.value.toFloat()
    val left = if (layoutDirection == LayoutDirection.Rtl) size.width - scrolled - width else scrolled
    drawRoundRect(
        color = color,
        topLeft = Offset(left + inset, inset),
        size = Size(width - inset * 2, size.height - inset * 2),
        cornerRadius = radius,
        style = Stroke(2.dp.toPx()),
    )
}

private val LocalTableText = compositionLocalOf { TextStyle.Default }

@Composable
private fun TableText(text: String, align: Alignment.Horizontal, color: Color = Color.Unspecified, maxLines: Int = Int.MAX_VALUE) {
    val resolved = if (color == Color.Unspecified) LocalKuiContentColor.current else color
    BasicText(
        text = text,
        style = LocalTableText.current.copy(
            color = resolved,
            textAlign = when (align) {
                Alignment.End -> TextAlign.End
                Alignment.CenterHorizontally -> TextAlign.Center
                else -> TextAlign.Start
            },
        ),
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
    )
}

private class CenteredVertically(private val horizontal: Alignment.Horizontal) : Alignment {
    override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection) =
        IntOffset(horizontal.align(size.width, space.width, layoutDirection), (space.height - size.height) / 2)
}
