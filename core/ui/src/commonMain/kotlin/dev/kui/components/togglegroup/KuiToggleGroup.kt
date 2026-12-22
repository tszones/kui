package dev.kui.components.togglegroup

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.rovingfocus.KuiRovingKeys
import dev.kui.components.rovingfocus.kuiRovingFocusGroup
import dev.kui.components.toggle.KuiToggleBox
import dev.kui.components.toggle.KuiToggleSize
import dev.kui.components.toggle.KuiToggleSurroundings
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.components.toggle.LocalKuiToggleSurroundings
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing

/**
 * A row of toggles, for one choice or for several.
 *
 * For one choice, such as left, center, or right, put a [KuiToggleGroupItem] in it for each option:
 *
 * ```
 * KuiToggleGroup(variant = KuiToggleVariant.Outline) {
 *     KuiToggleGroupItem(range == Day, { range = Day }, "Day")
 *     KuiToggleGroupItem(range == Week, { range = Week }, "Week")
 * }
 * ```
 *
 * For toggles that are on or off by themselves, such as bold and italic, use
 * [KuiToggle][dev.kui.components.toggle.KuiToggle]:
 *
 * ```
 * KuiToggleGroup {
 *     KuiToggle(bold, { bold = it }, "Bold", showLabel = false) { ... }
 *     KuiToggle(italic, { italic = it }, "Italic", showLabel = false) { ... }
 * }
 * ```
 *
 * The group is one stop for the Tab key, at the first toggle that is on. The arrow keys, Home, and
 * End move between the toggles without changing them. Disabled ones are skipped.
 *
 * Give the group a name with `Modifier.semantics { contentDescription = "Text style" }`.
 *
 * @param modifier applied to the group. With `Modifier.fillMaxWidth()`, joined toggles share the width.
 * @param variant [KuiToggleVariant.Outline] joins the toggles in one border, and makes their labels
 *   wrap when there is little room. [KuiToggleVariant.Default] leaves some space between them, and
 *   continues on the next line.
 * @param size height of the toggles.
 * @param content the toggles.
 */
@Composable
fun KuiToggleGroup(
    modifier: Modifier = Modifier,
    variant: KuiToggleVariant = KuiToggleVariant.Default,
    size: KuiToggleSize = KuiToggleSize.Medium,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val joined = variant == KuiToggleVariant.Outline
    val group = modifier
        .selectableGroup()
        .semantics { isTraversalGroup = true }
        .kuiRovingFocusGroup(KuiRovingKeys.All)

    CompositionLocalProvider(LocalKuiToggleSurroundings provides KuiToggleSurroundings(variant, size, joined)) {
        if (joined) {
            val shape = RoundedCornerShape(LocalKuiRadius.current.md)
            val policy = remember { JoinedMeasurePolicy() }
            Layout(
                content = content,
                modifier = group
                    .clip(shape)
                    .drawWithContent {
                        drawContent()
                        for (x in policy.lines) drawLine(x, colors.border)
                    }
                    .border(1.dp, colors.border, shape),
                measurePolicy = policy,
            )
        } else {
            FlowRow(
                modifier = group,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                content()
            }
        }
    }
}

private fun DrawScope.drawLine(x: Int, color: Color) {
    drawRect(color, Offset(x.toFloat(), 0f), Size(1.dp.roundToPx().toFloat(), size.height))
}

/**
 * One option of a [KuiToggleGroup] in which only one is selected.
 *
 * Accessibility services read it as a radio button with its position, such as "Week, 2 of 3".
 *
 * @param selected whether this option is chosen.
 * @param onClick called on click, Enter, or Space, also when the option is already selected. To
 *   allow no choice at all, clear it in that case.
 * @param label name of the option.
 * @param modifier applied to the item.
 * @param enabled when false, the item is dimmed and ignores input.
 * @param showLabel when false, the label is only read by accessibility services. Pass an [icon] then.
 * @param icon shown before the label. It follows
 *   [LocalKuiContentColor][dev.kui.theme.LocalKuiContentColor].
 */
@Composable
fun KuiToggleGroupItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    KuiToggleBox(
        on = selected,
        interaction = Modifier.selectable(selected, source, null, enabled, Role.RadioButton, onClick),
        source = source,
        label = label,
        modifier = modifier,
        enabled = enabled,
        variant = KuiToggleVariant.Default,
        size = KuiToggleSize.Medium,
        showLabel = showLabel,
        icon = icon,
    )
}

/** Places the items next to each other, as high as the highest one, with a line between them. */
private class JoinedMeasurePolicy : MeasurePolicy {
    /** Where the lines are. Set while the items are measured and read when they are drawn. */
    var lines: List<Int> = emptyList()
        private set

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val line = 1.dp.roundToPx()
        val between = line * maxOf(0, measurables.size - 1)
        val natural = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val width = (natural.sum() + between).coerceIn(constraints.minWidth, constraints.maxWidth)
        val widths = shareWidth(width - between, natural)
        val height = measurables.zip(widths) { item, own -> item.minIntrinsicHeight(own) }
            .maxOrNull().let { maxOf(it ?: 0, constraints.minHeight) }.coerceAtMost(constraints.maxHeight)
        val items = measurables.zip(widths) { item, own -> item.measure(Constraints.fixed(own, height)) }
        val starts = widths.runningFold(0) { x, own -> x + own + line }
        lines = starts.drop(1).dropLast(1).map {
            if (layoutDirection == LayoutDirection.Ltr) it - line else width - it
        }
        return layout(width, height) {
            items.forEachIndexed { at, item -> item.placeRelative(starts[at], 0) }
        }
    }
}

/**
 * Splits [width] into equal parts, except that a part that needs less than that leaves the rest to
 * the others when there is too little, and one that needs more gets it when there is enough.
 */
internal fun shareWidth(width: Int, natural: List<Int>): List<Int> {
    if (natural.isEmpty()) return natural
    val enough = width >= natural.sum()
    val widths = natural.toMutableList()
    var open = natural.indices.toList()
    var left = maxOf(0, width)
    while (open.isNotEmpty()) {
        val part = left / open.size
        val (settled, rest) = open.partition { if (enough) natural[it] > part else natural[it] < part }
        if (settled.isEmpty()) {
            open.forEachIndexed { at, item -> widths[item] = part + if (at < left % open.size) 1 else 0 }
            break
        }
        left -= settled.sumOf { natural[it] }
        open = rest
    }
    return widths
}
