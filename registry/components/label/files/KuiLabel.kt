package dev.kui.components.label

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

/**
 * Form field label in the Label typography token.
 *
 * Inside a toggleable or selectable row the label names the control for accessibility services.
 * Above a text field it is only visual, so also name the field:
 * `Modifier.semantics { contentDescription = "Email" }`.
 *
 * @param text label text.
 * @param modifier applied to the text.
 * @param enabled when false, uses [dev.kui.theme.KuiColors.mutedForeground] to match a disabled
 *   control.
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
