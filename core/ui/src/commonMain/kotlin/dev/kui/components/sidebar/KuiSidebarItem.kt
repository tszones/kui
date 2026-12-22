package dev.kui.components.sidebar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kui.components.overlay.KuiSide
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.tooltip.KuiTooltip
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.collectIsFocusVisibleAsState

/**
 * One page in a [KuiSidebar].
 *
 * Accessibility services read it as a tab with its position in its [KuiSidebarGroup], also while
 * the sidebar is collapsed and the label is hidden.
 *
 * @param selected whether this page is open. The item then has the accent background.
 * @param onClick called on click, Enter, or Space.
 * @param label name of the page. It wraps to a second line and then ends in an ellipsis. While the
 *   sidebar is collapsed, a tooltip shows it.
 * @param modifier applied to the item.
 * @param description second, muted line.
 * @param enabled when false, the item is dimmed and ignores input.
 * @param badge shown at the end, and at the corner of the icon while the sidebar is collapsed.
 *   Usually a [KuiCountBadge][dev.kui.components.badge.KuiCountBadge].
 * @param icon 16 to 20dp icon. It follows [LocalKuiContentColor].
 */
@Composable
fun KuiSidebarItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    badge: (@Composable () -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    SidebarRow(
        modifier = modifier,
        interaction = Modifier.selectable(selected, source, null, enabled, Role.Tab, onClick),
        source = source,
        selected = selected,
        label = label,
        description = description,
        enabled = enabled,
        badge = badge,
        icon = icon,
    )
}

/**
 * An item that does something other than open a page of the sidebar, such as the user in the footer
 * or a workspace switcher in the header. Accessibility services read it as a button.
 *
 * @param icon 16 to 20dp icon, or an avatar of up to 32dp.
 */
@Composable
fun KuiSidebarItem(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    badge: (@Composable () -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    SidebarRow(
        modifier = modifier,
        interaction = Modifier.clickable(source, null, enabled, role = Role.Button, onClick = onClick),
        source = source,
        selected = false,
        label = label,
        description = description,
        enabled = enabled,
        badge = badge,
        icon = icon,
    )
}

/** An item that only shows something, such as the logo and the name of the app in the header. */
@Composable
fun KuiSidebarItem(
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: @Composable () -> Unit,
) {
    SidebarRow(
        modifier = modifier,
        interaction = Modifier.semantics(mergeDescendants = true) { },
        source = null,
        selected = false,
        label = label,
        description = description,
        enabled = true,
        badge = null,
        icon = icon,
    )
}

@Composable
private fun SidebarRow(
    modifier: Modifier,
    interaction: Modifier,
    source: MutableInteractionSource?,
    selected: Boolean,
    label: String,
    description: String?,
    enabled: Boolean,
    badge: (@Composable () -> Unit)?,
    icon: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val iconBox = LocalKuiControlSizes.current.medium
    val sidebar = LocalSidebarLayout.current
    val labelShown by remember(sidebar) { derivedStateOf { sidebar == null || sidebar.progress.value > 0f } }

    val resolvedSource = source ?: remember { MutableInteractionSource() }
    val hovered by resolvedSource.collectIsHoveredAsState()
    val pressed by resolvedSource.collectIsPressedAsState()
    val focusVisible by resolvedSource.collectIsFocusVisibleAsState()
    val background by animateColorAsState(
        targetValue = when {
            selected || (pressed && enabled) -> colors.accent
            hovered && enabled -> colors.accent.copy(alpha = colors.accent.alpha * 0.6f)
            else -> colors.accent.copy(alpha = 0f)
        },
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-sidebar-item",
    )
    val contentColor = if (selected) colors.accentForeground else colors.foreground
    val mutedColor = if (selected) colors.accentForeground.copy(alpha = 0.7f) else colors.mutedForeground
    val shape = RoundedCornerShape(radius.md)

    // Around the item in both states, so that collapsing keeps what the item remembers.
    KuiTooltip(label, side = KuiSide.End, enabled = !labelShown) {
        Layout(
            contents = listOf(
                { Box { CompositionLocalProvider(LocalKuiContentColor provides contentColor, content = icon) } },
                {
                    if (labelShown) {
                        Column {
                            KuiText(
                                text = label,
                                variant = KuiTextVariant.Label,
                                color = contentColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (description != null) {
                                KuiText(
                                    text = description,
                                    variant = KuiTextVariant.Caption,
                                    color = mutedColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                },
                { if (badge != null) Box { badge() } },
            ),
            modifier = modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clip(shape)
                .background(background)
                .then(interaction)
                .then(
                    if (labelShown) {
                        Modifier
                    } else {
                        Modifier.semantics {
                            contentDescription = if (description == null) label else "$label, $description"
                        }
                    },
                )
                .drawBehind {
                    if (focusVisible && enabled) {
                        val inset = 1.dp.toPx()
                        drawRoundRect(
                            color = colors.ring,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(radius.md.toPx() - inset),
                            style = Stroke(2.dp.toPx()),
                        )
                    }
                },
        ) { (iconSlot, labelSlot, badgeSlot), constraints ->
            val open = sidebar?.progress?.value ?: 1f
            val box = iconBox.roundToPx()
            val gap = spacing.xs.roundToPx()
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val openWidth = sidebar?.itemWidth?.roundToPx() ?: constraints.maxWidth

            val iconPlaceable = iconSlot.first().measure(loose)
            val badgePlaceable = badgeSlot.firstOrNull()?.measure(loose)
            val badgeEnd = spacing.sm.roundToPx()
            val badgeSpace = if (badgePlaceable == null) badgeEnd else badgePlaceable.width + badgeEnd + gap
            val labelPlaceable = labelSlot.firstOrNull()?.measure(
                loose.copy(maxWidth = maxOf(0, openWidth - box - gap - badgeSpace)),
            )

            val openHeight = maxOf(box, (labelPlaceable?.height ?: 0) + gap * 2)
            val height = lerp(box, openHeight, open)
            val width = constraints.maxWidth
            layout(width, height) {
                iconPlaceable.placeRelative((box - iconPlaceable.width) / 2, (height - iconPlaceable.height) / 2)
                labelPlaceable?.placeRelativeWithLayer(box + gap, (height - labelPlaceable.height) / 2) { alpha = open }
                if (badgePlaceable != null) {
                    // Slides from the end of the row to the corner of the icon.
                    val centered = (height - badgePlaceable.height) / 2
                    badgePlaceable.placeRelative(
                        x = width - badgePlaceable.width - lerp(1.dp.roundToPx(), badgeEnd, open),
                        y = lerp(1.dp.roundToPx(), centered, open),
                    )
                }
            }
        }
    }
}
