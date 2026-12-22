package dev.kui.components.label

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

/**
 * Form field label using the Label typography token.
 *
 * Renders [text] in the theme foreground color. When [enabled] is false the label uses the
 * muted foreground color to match disabled form controls. No Material dependency.
 */
@Composable
fun KuiLabel(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalKuiColors.current
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Label,
        color = if (enabled) colors.foreground else colors.mutedForeground,
    )
}
