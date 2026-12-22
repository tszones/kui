package dev.kui.components.datatable

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.table.KuiTableCellPlace
import dev.kui.components.table.KuiTableRowPolicy
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography

/** What all rows and the header share. It stays the same object, so a row is only composed again when its own data changes. */
@Stable
internal class DataTableStyle(val state: KuiDataTableState, val grid: DataTableGrid, val color: Color, val striped: Boolean) {
    /** Whether the active cell has a ring. */
    var showsFocus by mutableStateOf(false)
}

/**
 * The newest callbacks of the caller, for the same reason. Not in a `rememberUpdatedState`: two references
 * to a local function are equal even when they captured different values, so it would keep the first one.
 */
@Stable
internal class DataTableActions<T> {
    /** A click on a header: sorts, or selects all. */
    var header: (Int) -> Unit = {}
    var sortable by mutableStateOf(false)
    var open by mutableStateOf<((T) -> Unit)?>(null)
    var press: (row: Int, column: Int) -> Unit = { _, _ -> }
    var key: (KeyEvent) -> Boolean = { false }
    var select: (row: Int, range: Boolean) -> Unit = { _, _ -> }
}

@Composable
internal fun <T> DataTableRow(
    style: DataTableStyle,
    row: T,
    index: Int,
    columns: List<KuiDataTableColumn<T>>,
    actions: DataTableActions<T>,
    isLast: Boolean,
    selected: Boolean,
    labels: KuiDataTableLabels,
) {
    val colors = LocalKuiColors.current
    val grid = style.grid
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val open = actions.open
    val striped = style.striped && index % 2 == 1
    val tint = animateColorAsState(
        targetValue = when {
            selected -> colors.accent
            hovered && open != null -> colors.accent.copy(alpha = colors.accent.alpha * if (striped) 0.75f else 0.5f)
            striped -> colors.muted.copy(alpha = colors.muted.alpha * 0.5f)
            // Not Color.Transparent, which is black: the row would darken on its way to the accent.
            else -> colors.accent.copy(alpha = 0f)
        },
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-data-table-row",
    )
    val now by rememberUpdatedState(index to row)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    CompositionLocalProvider(LocalKuiContentColor provides if (selected) colors.accentForeground else colors.foreground) {
        RowLayout(
            grid = grid,
            modifier = Modifier
                .hoverable(source)
                .pointerInput(actions, grid, rtl) {
                    awaitEachGesture {
                        // Not one that a button in the row has taken.
                        val down = awaitFirstDown()
                        if (down.type == PointerType.Mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        up.consume()
                        val x = if (rtl) size.width - up.position.x else up.position.x
                        val at = grid.columnAt(x)
                        actions.press(now.first, at)
                        if (grid.columns[at].isSelect) {
                            actions.select(now.first, currentEvent.keyboardModifiers.isShiftPressed)
                        } else {
                            actions.open?.invoke(now.second)
                        }
                    }
                }
                .drawBehind {
                    drawRect(tint.value)
                    if (!isLast) drawRowLine(colors.border)
                },
        ) { at ->
            val column = columns[at]
            if (column.isSelect) {
                SelectCell(
                    style = style,
                    row = index,
                    state = ToggleableState(selected),
                    // Which row it is, for someone who cannot see it.
                    name = labels.selectRow + ": " + columns.getOrNull(1)?.text?.invoke(row).orEmpty(),
                    tint = tint,
                    line = !isLast,
                    onClick = { actions.select(index, false) },
                )
                return@RowLayout
            }
            DataTableCell(style, index, at, column, row, tint, line = !isLast, selected = selected, onClick = open?.let { { it(row) } })
        }
    }
}

/** A checkbox that is as large as its cell. The row or the header takes the clicks. */
@Composable
internal fun SelectCell(
    style: DataTableStyle,
    row: Int,
    state: ToggleableState,
    name: String,
    tint: State<Color>?,
    line: Boolean,
    onClick: () -> Unit,
) {
    val place = remember { KuiTableCellPlace(0, 1) }
    Box(
        modifier = place
            .semantics(mergeDescendants = true) {
                collectionItemInfo = CollectionItemInfo(row + 1, 1, 0, 1)
                role = Role.Checkbox
                toggleableState = state
                contentDescription = name
                onClick { onClick(); true }
            }
            .cellBackground(style, place, row, tint, line)
            .padding(vertical = LocalKuiSpacing.current.sm),
        contentAlignment = CenteredVertically(Alignment.CenterHorizontally),
    ) {
        KuiCheckbox(state, onClick = null)
    }
}

/** Stands for a row while there is none to show. */
@Composable
internal fun PlaceholderRow(style: DataTableStyle, columns: List<KuiDataTableColumn<*>>, index: Int) {
    val spacing = LocalKuiSpacing.current
    val border = LocalKuiColors.current.border
    RowLayout(style.grid, Modifier.clearAndSetSemantics {}.drawBehind { drawRowLine(border) }) { at ->
        val column = columns[at]
        val place = remember(at) { KuiTableCellPlace(at, 1) }
        Box(
            modifier = place
                .cellBackground(style, place, row = PlaceholderIndex, tint = null, line = true)
                .padding(horizontal = if (column.isSelect) 0.dp else spacing.md, vertical = spacing.sm),
            contentAlignment = CenteredVertically(if (column.isSelect) Alignment.CenterHorizontally else column.align),
        ) {
            // Of different lengths, like text.
            KuiSkeleton(if (column.isSelect) Modifier.size(16.dp) else Modifier.fillMaxWidth(0.5f + (index * 3 + at * 5) % 4 * 0.1f).height(12.dp))
        }
    }
}

/** No row that the arrow keys can reach. */
private const val PlaceholderIndex = -2

/** Composes only the columns on the screen, and the pinned one. */
@Composable
internal fun RowLayout(grid: DataTableGrid, modifier: Modifier, cell: @Composable (Int) -> Unit) {
    val minHeight = LocalKuiControlSizes.current.medium + LocalKuiSpacing.current.xs
    Layout(
        content = {
            for (at in 0 until grid.pinned) key(at) { cell(at) }
            for (at in grid.visible) key(at) { cell(at) }
        },
        modifier = modifier.fillMaxWidth(),
        measurePolicy = remember(grid, minHeight) { KuiTableRowPolicy(grid, minHeight) },
    )
}

@Composable
private fun <T> DataTableCell(
    style: DataTableStyle,
    index: Int,
    at: Int,
    column: KuiDataTableColumn<T>,
    row: T,
    tint: State<Color>,
    line: Boolean,
    selected: Boolean,
    onClick: (() -> Unit)?,
) {
    val spacing = LocalKuiSpacing.current
    val place = remember(at) { KuiTableCellPlace(at, 1) }
    val text = column.text(row)
    val modifier = place
        .semantics(mergeDescendants = true) {
            collectionItemInfo = CollectionItemInfo(index + 1, 1, at, 1)
            if (selected) this.selected = true
            if (column.cell != null && text.isNotEmpty()) contentDescription = text
            if (onClick != null) onClick { onClick(); true }
        }
        .cellBackground(style, place, index, tint, line)
        .padding(horizontal = spacing.md, vertical = spacing.sm)
    if (column.cell == null) {
        // Without a box around it: a full screen has hundreds of these, and each node takes time while scrolling.
        DataTableText(text, column.align, LocalKuiTypography.current.body, modifier)
    } else {
        Box(modifier, contentAlignment = CenteredVertically(column.align)) { column.cell.invoke(row) }
    }
}

/** The background that covers what scrolls below a pinned cell, and the ring of the active one. */
@Composable
internal fun Modifier.cellBackground(style: DataTableStyle, place: KuiTableCellPlace, row: Int, tint: State<Color>?, line: Boolean): Modifier {
    val colors = LocalKuiColors.current
    val grid = style.grid
    return drawWithContent {
        // The cell can be lower than its row.
        val top = -place.top.toFloat()
        val area = Size(size.width, place.rowHeight.toFloat())
        val width = 1.dp.toPx()
        if (place.pinned) {
            drawRect(style.color, Offset(0f, top), area)
            if (tint != null) drawRect(tint.value, Offset(0f, top), area)
            if (line) drawRect(colors.border, Offset(0f, top + area.height - width), Size(area.width, width))
            if (grid.horizontal.value > 0 && place.column == grid.pinned - 1) {
                drawRect(colors.border, Offset(if (layoutDirection == LayoutDirection.Rtl) 0f else area.width - width, top), Size(width, area.height))
            }
        }
        drawContent()
        if (style.showsFocus && style.state.active == CellAddress(row, place.column)) {
            val inset = 2.dp.toPx()
            drawRoundRect(
                color = colors.ring,
                topLeft = Offset(inset, top + inset),
                size = Size(area.width - inset * 2, area.height - inset * 2),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(2.dp.toPx()),
            )
        }
    }
}

internal fun DrawScope.drawRowLine(color: Color) {
    val width = 1.dp.toPx()
    drawRect(color, Offset(0f, size.height - width), Size(size.width, width))
}

/** One line, so that all rows have the same height. */
@Composable
internal fun DataTableText(text: String, align: Alignment.Horizontal, style: TextStyle, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(
            color = LocalKuiContentColor.current,
            textAlign = when (align) {
                Alignment.End -> TextAlign.End
                Alignment.CenterHorizontally -> TextAlign.Center
                else -> TextAlign.Start
            },
        ),
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
    )
}

internal class CenteredVertically(private val horizontal: Alignment.Horizontal) : Alignment {
    override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection) =
        IntOffset(horizontal.align(size.width, space.width, layoutDirection), (space.height - size.height) / 2)
}
