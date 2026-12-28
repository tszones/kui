package dev.kui.components.buttongroup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState

/**
 * Adjacent actions inside one border. Each enabled [KuiButtonGroupItem] has its own Tab stop.
 * A horizontal group stacks when the labels need more room. A vertical group always stacks.
 * A dropdown menu can wrap an item to make a split button.
 */
@Composable
fun KuiButtonGroup(
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Horizontal,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(LocalKuiRadius.current.md)
    val border = LocalKuiColors.current.border
    // The background shows through the gaps between items, including behind a menu trigger.
    Layout(
        content = content,
        modifier = modifier.semantics { isTraversalGroup = true }.clip(shape).background(border).border(1.dp, border, shape),
    ) { items, constraints ->
        val line = 1.dp.roundToPx()
        val gaps = (items.size - 1).coerceAtLeast(0) * line
        val natural = items.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val rowWidth = natural.sum() + gaps
        val stack = orientation == Orientation.Vertical || rowWidth > constraints.maxWidth
        val width = constraints.constrainWidth(if (stack) natural.maxOrNull() ?: 0 else rowWidth)
        val widths = if (stack) List(items.size) { width } else distribute(natural, width - rowWidth)
        val heights = items.mapIndexed { index, item -> item.minIntrinsicHeight(widths[index]) }
        val columnHeight = heights.sum() + gaps
        val height = constraints.constrainHeight(if (stack) columnHeight else heights.maxOrNull() ?: 0)
        val sizes = if (stack) distribute(heights, height - columnHeight) else List(items.size) { height }
        val children = items.mapIndexed { index, item -> item.measure(Constraints.fixed(widths[index], sizes[index])) }
        layout(width, height) {
            var start = 0
            for (child in children) {
                if (stack) child.placeRelative(0, start) else child.placeRelative(start, 0)
                start += line + if (stack) child.height else child.width
            }
        }
    }
}

private fun distribute(sizes: List<Int>, extra: Int): List<Int> {
    var left = extra
    return sizes.mapIndexed { index, size ->
        val share = (left / (sizes.size - index)).coerceAtLeast(-size)
        left -= share
        size + share
    }
}

/** A momentary action. For an icon alone set [showLabel] to false and supply its name in [label]. */
@Composable
fun KuiButtonGroupItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = LocalKuiColors.current
    val size = LocalKuiControlSizes.current.medium
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusVisibleAsState()
    val active = enabled && (hovered || pressed)
    val foreground = if (active) colors.accentForeground else colors.foreground
    Row(
        modifier = modifier
            .sizeIn(minWidth = size, minHeight = size)
            .background(if (active) colors.accent else colors.background)
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = label })
            // Leave the outside pixel for the shared outline.
            .padding(1.dp)
            .then(if (focused && enabled) Modifier.border(2.dp, colors.ring, RoundedCornerShape(LocalKuiRadius.current.sm)) else Modifier)
            .padding(horizontal = if (showLabel) 11.dp else 3.dp, vertical = 3.dp)
            .alpha(if (enabled) 1f else 0.5f),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalKuiContentColor provides foreground) { icon?.invoke() }
        if (showLabel) {
            BasicText(label, style = LocalKuiTypography.current.label.copy(color = foreground, textAlign = TextAlign.Center))
        }
    }
}
