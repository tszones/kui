package dev.kui.components.toggle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.components.rovingfocus.kuiRovingFocusItem
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing

/** What a toggle takes over from the group around it. */
internal data class KuiToggleSurroundings(
    val variant: KuiToggleVariant,
    val size: KuiToggleSize,
    /** Whether the toggles touch each other and the group draws the border. */
    val joined: Boolean,
)

internal val LocalKuiToggleSurroundings = compositionLocalOf<KuiToggleSurroundings?> { null }

/**
 * A button that stays on until it is pressed again, such as Bold in a toolbar.
 *
 * ```
 * KuiToggle(bold, { bold = it }, label = "Bold", showLabel = false) {
 *     KuiIcon(KuiIcons.LetterB, contentDescription = null)
 * }
 * ```
 *
 * For a setting with a name next to it, use a switch or a checkbox. To put several toggles in a
 * row, wrap them in a `KuiToggleGroup`.
 *
 * Accessibility services read it as a button that is on or off.
 *
 * @param checked whether it is on.
 * @param onCheckedChange called with the new state on click, Enter, or Space.
 * @param label name of the toggle. It should not change with the state: "Mute", not "Unmute".
 * @param modifier applied to the toggle.
 * @param enabled when false, the toggle is dimmed and ignores input.
 * @param variant with or without a border. A group decides this for its toggles.
 * @param size height of the toggle. A group decides this for its toggles.
 * @param showLabel when false, the label is only read by accessibility services. Pass an [icon] then.
 * @param icon shown before the label. It follows [LocalKuiContentColor].
 */
@Composable
fun KuiToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: KuiToggleVariant = KuiToggleVariant.Default,
    size: KuiToggleSize = KuiToggleSize.Medium,
    showLabel: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    KuiToggleBox(
        on = checked,
        interaction = Modifier.toggleable(checked, source, null, enabled, Role.Button, onCheckedChange),
        source = source,
        label = label,
        modifier = modifier,
        enabled = enabled,
        variant = variant,
        size = size,
        showLabel = showLabel,
        icon = icon,
    )
}

/** What [KuiToggle] and the items of a `KuiToggleGroup` look like. [interaction] makes them different. */
@Composable
internal fun KuiToggleBox(
    on: Boolean,
    interaction: Modifier,
    source: MutableInteractionSource,
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    variant: KuiToggleVariant,
    size: KuiToggleSize,
    showLabel: Boolean,
    icon: (@Composable () -> Unit)?,
) {
    val surroundings = LocalKuiToggleSurroundings.current
    val joined = surroundings?.joined == true
    val resolvedVariant = surroundings?.variant ?: variant
    val resolvedSize = surroundings?.size ?: size
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val controlSizes = LocalKuiControlSizes.current
    val height = when (resolvedSize) {
        KuiToggleSize.Small -> controlSizes.small
        KuiToggleSize.Medium -> controlSizes.medium
        KuiToggleSize.Large -> controlSizes.large
    }

    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()
    val active = enabled && (hovered || pressed)

    val colorSpec = tween<Color>(LocalKuiMotion.current.fastMillis)
    val background by animateColorAsState(
        // Not Color.Transparent, which is black: the toggle would darken on its way to the accent.
        targetValue = colors.accent.copy(alpha = colors.accent.alpha * if (on || (enabled && pressed)) 1f else if (active) 0.5f else 0f),
        animationSpec = colorSpec,
        label = "kui-toggle-background",
    )
    val contentColor by animateColorAsState(
        targetValue = if (on || active) colors.accentForeground else colors.mutedForeground,
        animationSpec = colorSpec,
        label = "kui-toggle-content",
    )

    val shape = if (joined) RectangleShape else RoundedCornerShape(radius.md)
    Row(
        modifier = modifier
            .then(if (joined) Modifier else Modifier.kuiFocusRing(focusVisible && enabled, colors.ring, radius.md))
            .alpha(if (enabled) 1f else 0.5f)
            .defaultMinSize(minWidth = height, minHeight = height)
            .clip(shape)
            .background(background)
            .then(
                if (resolvedVariant == KuiToggleVariant.Outline && !joined) Modifier.border(1.dp, colors.border, shape) else Modifier,
            )
            .kuiRovingFocusItem(selected = on, enabled = enabled)
            .then(interaction)
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = label })
            .drawBehind {
                // Toggles that touch have no space around them, so the ring is inside.
                if (joined && focusVisible && enabled) {
                    val inset = 2.dp.toPx()
                    drawRoundRect(
                        color = colors.ring,
                        topLeft = Offset(inset, inset),
                        size = Size(this.size.width - inset * 2, this.size.height - inset * 2),
                        cornerRadius = CornerRadius(maxOf(0f, radius.md.toPx() - inset)),
                        style = Stroke(2.dp.toPx()),
                    )
                }
            }
            .padding(horizontal = if (showLabel) 10.dp else 0.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalKuiContentColor provides contentColor) {
            icon?.invoke()
            if (showLabel) {
                BasicText(
                    text = label,
                    modifier = Modifier.weight(1f, fill = false),
                    style = LocalKuiTypography.current.label.let {
                        if (resolvedSize == KuiToggleSize.Small) it.copy(color = contentColor, fontSize = 12.sp, lineHeight = 16.sp) else it.copy(color = contentColor)
                    },
                )
            }
        }
    }
}
