package dev.kui.components.alert

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography

/** Color of the icon and title inside [KuiAlert]. */
val LocalKuiAlertContentColor = compositionLocalOf { Color.Unspecified }

/**
 * Message shown in the page, next to what it is about.
 *
 * Fills the available width. [KuiAlertVariant.Destructive] draws the border, icon, and title in
 * [dev.kui.theme.KuiColors.destructive]. Compose it with [KuiAlertTitle] and
 * [KuiAlertDescription].
 *
 * Accessibility services read the alert as one item. Compose has no alert role, so the alert is a
 * polite live region: when it appears or changes, it is announced after the current speech. For
 * something that cannot wait, pass
 * `Modifier.semantics { liveRegion = LiveRegionMode.Assertive }`.
 *
 * @param modifier applied to the alert.
 * @param variant visual style.
 * @param icon 16dp icon, centered on the first line of the title. Read
 *   [LocalKuiAlertContentColor] to follow the variant color.
 * @param content title, description, and any actions, stacked.
 */
@Composable
fun KuiAlert(
    modifier: Modifier = Modifier,
    variant: KuiAlertVariant = KuiAlertVariant.Default,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current

    val contentColor: Color
    val borderColor: Color
    when (variant) {
        KuiAlertVariant.Default -> {
            contentColor = colors.cardForeground
            borderColor = colors.border
        }
        KuiAlertVariant.Destructive -> {
            contentColor = colors.destructive
            borderColor = colors.destructive
        }
    }

    KuiSurface(
        modifier = modifier
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .fillMaxWidth(),
        border = BorderStroke(1.dp, borderColor),
    ) {
        CompositionLocalProvider(
            LocalKuiAlertContentColor provides contentColor,
            LocalKuiContentColor provides contentColor,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                if (icon != null) {
                    Box(
                        modifier = Modifier.heightIn(min = titleHeight()),
                        contentAlignment = Alignment.Center,
                    ) {
                        icon()
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    content()
                }
            }
        }
    }
}

/** Alert heading using the label typography token and the variant color. */
@Composable
fun KuiAlertTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiAlertContentColor.current,
) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Label,
        color = color,
    )
}

/** Supporting text for an alert, using muted foreground in every variant. */
@Composable
fun KuiAlertDescription(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.mutedForeground,
) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Body,
        color = color,
    )
}

/** Height of a one-line title. Text is trimmed to its font, so this is not the line height of the label. */
@Composable
private fun titleHeight(): Dp {
    val style = LocalKuiTypography.current.label
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 1)
    return remember(measurer, style, density) {
        with(density) { measurer.measure("A", style).size.height.toDp() }
    }
}
