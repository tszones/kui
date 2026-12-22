package dev.kui.components.item

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import kotlin.math.roundToInt

/** Whether the item is a row of a [KuiItemGroup], which draws the frame for it. */
internal val LocalKuiItemInGroup = compositionLocalOf { false }

/** Color of [KuiItemDescription] and [KuiItemValue], readable on the background of the row. */
private val LocalKuiItemMutedColor = compositionLocalOf { Color.Unspecified }

/**
 * One row of content: an icon or avatar, a title with a description, and a value, a control, or
 * an arrow at the end.
 *
 * This overload only shows something. Other overloads make the whole row clickable, selectable, or
 * a switch.
 *
 * ```
 * KuiItem(trailing = { KuiItemValue("2.4.1") }) {
 *     KuiItemTitle("Version")
 * }
 * ```
 *
 * Fills the available width. When [trailing] and the title do not fit side by side, for example
 * at a large system font size, [trailing] moves below the title. Accessibility services read the
 * row as one item; buttons inside it stay separate. Put rows in a [KuiItemGroup] for a framed list
 * with lines between them.
 *
 * @param modifier applied to the row.
 * @param variant visual style. A [KuiItemGroup] ignores it.
 * @param leading icon or avatar at the start. It is centered on a title with a short description
 *   and stays at the top of longer text. Icons follow [LocalKuiContentColor].
 * @param trailing a [KuiItemValue], a control, a [KuiItemChevron], or several of them.
 * @param content [KuiItemTitle] and [KuiItemDescription], stacked.
 */
@Composable
fun KuiItem(
    modifier: Modifier = Modifier,
    variant: KuiItemVariant = KuiItemVariant.Default,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    ItemRow(
        modifier = modifier,
        interaction = Modifier.semantics(mergeDescendants = true) { },
        source = null,
        variant = variant,
        enabled = true,
        selected = false,
        leading = leading,
        trailing = trailing,
        content = content,
    )
}

/**
 * A row that does something when it is clicked, such as opening a page.
 *
 * ```
 * KuiItem(
 *     onClick = { open(Language) },
 *     trailing = {
 *         KuiItemValue("English")
 *         KuiItemChevron()
 *     },
 * ) {
 *     KuiItemTitle("Language")
 * }
 * ```
 *
 * A button in [trailing] keeps its own click and focus.
 *
 * @param onClick called on click, Enter, or Space.
 * @param enabled when false, the row is dimmed and ignores input.
 */
@Composable
fun KuiItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiItemVariant = KuiItemVariant.Default,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    ItemRow(
        modifier = modifier,
        interaction = Modifier.clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        ),
        source = source,
        variant = variant,
        enabled = enabled,
        selected = false,
        leading = leading,
        trailing = trailing,
        content = content,
    )
}

/**
 * A row that can be the selected one, such as the open message next to its text, or one of several
 * choices.
 *
 * For a choice, set [role] to [Role.RadioButton], put the rows in
 * `KuiItemGroup(Modifier.selectableGroup())`, and draw the control without a click of its own, so
 * that it is not read twice:
 *
 * ```
 * KuiItem(
 *     selected = plan == Pro,
 *     onClick = { plan = Pro },
 *     role = Role.RadioButton,
 *     trailing = { KuiRadioButton(selected = plan == Pro, onClick = null) },
 * ) {
 *     KuiItemTitle("Pro")
 * }
 * ```
 *
 * @param selected whether the row is selected. It then has the accent background, except with
 *   [Role.RadioButton], where the control shows it.
 * @param onClick called on click, Enter, or Space.
 * @param enabled when false, the row and the controls in it are dimmed, and input is ignored.
 * @param role what accessibility services call the row.
 */
@Composable
fun KuiItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiItemVariant = KuiItemVariant.Default,
    enabled: Boolean = true,
    role: Role? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    ItemRow(
        modifier = modifier,
        interaction = Modifier.selectable(
            selected = selected,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        ),
        source = source,
        variant = variant,
        enabled = enabled,
        selected = selected && role != Role.RadioButton,
        leading = leading,
        trailing = trailing,
        content = content,
    )
}

/**
 * A row that is a switch or a checkbox as a whole.
 *
 * Draw the control without a callback of its own. The row then has the only click, focus, and
 * name, and accessibility services read it once:
 *
 * ```
 * KuiItem(
 *     checked = wifi,
 *     onCheckedChange = { wifi = it },
 *     trailing = { KuiSwitch(checked = wifi, onCheckedChange = null) },
 * ) {
 *     KuiItemTitle("Wi-Fi")
 * }
 * ```
 *
 * @param checked whether the switch or checkbox is on.
 * @param onCheckedChange called with the new value on click, Enter, or Space.
 * @param enabled when false, the row and the control in it are dimmed, and input is ignored.
 *   Leave `enabled` of the control alone.
 * @param role [Role.Switch] or [Role.Checkbox], to match the control.
 */
@Composable
fun KuiItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiItemVariant = KuiItemVariant.Default,
    enabled: Boolean = true,
    role: Role = Role.Switch,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    ItemRow(
        modifier = modifier,
        interaction = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = role,
            onValueChange = onCheckedChange,
        ),
        source = source,
        variant = variant,
        enabled = enabled,
        selected = false,
        leading = leading,
        trailing = trailing,
        content = content,
    )
}

/** Main text of a [KuiItem], using the label typography token. Wraps unless [maxLines] is set. */
@Composable
fun KuiItemTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Label,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Supporting text under a [KuiItemTitle]. Wraps unless [maxLines] is set. */
@Composable
fun KuiItemDescription(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiItemMutedColor.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Body,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Current value at the end of a [KuiItem], such as the chosen language. Wraps unless [maxLines]
 * is set, and leaves room for what comes after it.
 */
@Composable
fun RowScope.KuiItemValue(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiItemMutedColor.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    KuiText(
        text = text,
        modifier = modifier.weight(1f, fill = false),
        variant = KuiTextVariant.Body,
        color = color,
        textAlign = TextAlign.End,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Small arrow at the end of a [KuiItem] that opens a page. It points left in right-to-left
 * layouts. Accessibility services skip it: the row is already a button.
 */
@Composable
fun KuiItemChevron(
    modifier: Modifier = Modifier,
    color: Color = LocalKuiItemMutedColor.current,
) {
    Canvas(modifier.size(16.dp)) {
        val mirrored = layoutDirection == LayoutDirection.Rtl
        fun x(value: Float) = (if (mirrored) 16f - value else value).dp.toPx()
        val path = Path().apply {
            moveTo(x(6f), 4.dp.toPx())
            lineTo(x(10f), 8.dp.toPx())
            lineTo(x(6f), 12.dp.toPx())
        }
        drawPath(path, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun ItemRow(
    modifier: Modifier,
    interaction: Modifier,
    source: MutableInteractionSource?,
    variant: KuiItemVariant,
    enabled: Boolean,
    selected: Boolean,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable RowScope.() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val motion = LocalKuiMotion.current
    val inGroup = LocalKuiItemInGroup.current

    val resolvedSource = source ?: remember { MutableInteractionSource() }
    val hovered by resolvedSource.collectIsHoveredAsState()
    val pressed by resolvedSource.collectIsPressedAsState()
    val focusVisible by resolvedSource.collectIsFocusVisibleAsState()

    val resting = if (variant == KuiItemVariant.Muted && !inGroup) {
        colors.muted.copy(alpha = colors.muted.alpha * 0.5f)
    } else {
        // Not Color.Transparent, which is black: the row would darken on its way to the accent.
        colors.accent.copy(alpha = 0f)
    }
    val background by animateColorAsState(
        targetValue = when {
            selected || (pressed && enabled) -> colors.accent
            hovered && enabled -> colors.accent.copy(alpha = colors.accent.alpha * 0.5f)
            else -> resting
        },
        animationSpec = tween(motion.fastMillis),
        label = "kui-item-background",
    )

    val shape = if (inGroup) RectangleShape else RoundedCornerShape(radius.lg)
    val contentColor = if (selected) colors.accentForeground else colors.foreground
    // The muted text color is made for quiet surfaces, and a theme may have a strong accent.
    val mutedColor = if (selected) colors.accentForeground.copy(alpha = 0.7f) else colors.mutedForeground

    CompositionLocalProvider(
        LocalKuiContentColor provides contentColor,
        LocalKuiItemMutedColor provides mutedColor,
        LocalKuiItemInGroup provides false,
    ) {
        ItemLayout(
            modifier = modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clip(shape)
                .background(background)
                .then(
                    if (variant == KuiItemVariant.Outline && !inGroup) {
                        Modifier.border(1.dp, colors.border, shape)
                    } else {
                        Modifier
                    },
                )
                .then(interaction)
                .drawWithContent {
                    drawContent()
                    if (focusVisible && enabled) {
                        // Inside the row, because the group and a scrolling parent clip what is outside.
                        val inset = (if (inGroup) 3.dp else 1.dp).toPx()
                        drawRoundRect(
                            color = colors.ring,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(radius.lg.toPx() - inset),
                            style = Stroke(2.dp.toPx()),
                        )
                    }
                }
                .heightIn(min = LocalKuiControlSizes.current.large + spacing.xs)
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            leading = leading,
            trailing = trailing,
            content = content,
        )
    }
}

/**
 * Places the three slots in a row, or [trailing] below [content] when there is no room for it.
 *
 * Works without intrinsic sizes, so that lists and other lazy content can be used in the slots.
 */
@Composable
private fun ItemLayout(
    modifier: Modifier,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable RowScope.() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val spacing = LocalKuiSpacing.current
    val label = LocalKuiTypography.current.label
    val slots: List<@Composable () -> Unit> = listOf(
        { if (leading != null) Row(content = { leading() }) },
        { Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { content() } },
        {
            if (trailing != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing,
                )
            }
        },
    )
    Layout(contents = slots, modifier = modifier) { (leadingSlot, contentSlot, trailingSlot), constraints ->
        val gap = spacing.md.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val start = leadingSlot.firstOrNull()?.measure(loose)
        val startWidth = if (start == null) 0 else start.width + gap

        val rest = loose.offset(horizontal = -startWidth)
        val end = trailingSlot.firstOrNull()?.measure(rest)
        val endWidth = if (end == null) 0 else end.width + gap

        // Something narrow keeps its place, and the text wraps next to it. Something wide goes
        // below the text, unless the text is short. Large type needs the room sooner, because
        // otherwise a single long word would be broken.
        val share = if (fontScale > 1.3f) 4 else 2
        val narrow = end == null || !rest.hasBoundedWidth || end.width <= rest.maxWidth / share
        val text = contentSlot.first().measure(if (narrow) rest.offset(horizontal = -endWidth) else rest)
        val below = !narrow && text.width + endWidth > rest.maxWidth

        val rowGap = if (below) spacing.sm.roundToPx() else 0
        val endHeight = end?.height ?: 0
        val textHeight = if (below) text.height + rowGap + endHeight else maxOf(text.height, endHeight)
        val width = constraints.constrainWidth(
            if (constraints.hasBoundedWidth) constraints.maxWidth else startWidth + text.width + endWidth,
        )
        val height = constraints.constrainHeight(maxOf(textHeight, start?.height ?: 0))

        // Up to a title and one line of description.
        val line = if (label.lineHeight.isSp) label.lineHeight.roundToPx() else 0
        val short = text.height <= line * 5 / 2
        // Halfway up the capital letters of the first line. The height of the line would not do,
        // because it depends on the font of the system.
        val baseline = text[FirstBaseline]
        val firstLine = if (baseline != AlignmentLine.Unspecified && label.fontSize.isSp) {
            baseline - (label.fontSize.toPx() * 0.35f).roundToInt()
        } else {
            line / 2
        }
        layout(width, height) {
            fun centered(size: Int) = (height - size) / 2
            val textTop = centered(textHeight)
            if (start != null) {
                val onFirstLine = textTop + maxOf(0, firstLine - start.height / 2)
                start.placeRelative(0, if (short && !below) centered(start.height) else onFirstLine)
            }
            text.placeRelative(startWidth, if (below) textTop else centered(text.height))
            end?.placeRelative(
                x = width - end.width,
                y = if (below) textTop + text.height + rowGap else centered(end.height),
            )
        }
    }
}
