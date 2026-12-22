package dev.kui.components.field

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing

/**
 * A form control with a label above it, and a description and an error message below.
 *
 * ```
 * KuiField("Email", description = "We only use it to sign you in.") { field ->
 *     KuiInput(value = email, onValueChange = { email = it }, modifier = field)
 * }
 * ```
 *
 * [control] gets a modifier that ties the control to the texts: accessibility services read [label]
 * as its name and [error] as its error, and a click on the label moves focus to it. Pass it to the
 * control, or nothing is tied. It works with every control that takes a modifier, such as a text
 * field, a text area, or a select. For a switch or a checkbox, use a row that is clickable as a
 * whole instead.
 *
 * @param label name of the control.
 * @param modifier applied to the whole field.
 * @param description help that is always shown.
 * @param error what is wrong, or null. Also pass `isError = true` to the control, which draws its
 *   border in [dev.kui.theme.KuiColors.destructive].
 * @param enabled when false, dims the label to match a disabled control.
 * @param control the control, with the modifier it has to use.
 */
@Composable
fun KuiField(
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    control: @Composable (Modifier) -> Unit,
) {
    val colors = LocalKuiColors.current
    val focusRequester = remember { FocusRequester() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm)) {
        KuiLabel(
            text = label,
            // The control has this name already, so it would be read twice.
            modifier = Modifier
                .semantics { hideFromAccessibility() }
                .then(
                    if (!enabled) {
                        Modifier
                    } else {
                        Modifier.pointerInput(focusRequester) {
                            detectTapGestures { focusRequester.requestFocus() }
                        }
                    },
                ),
            enabled = enabled,
        )
        control(
            Modifier
                .focusRequester(focusRequester)
                .semantics {
                    contentDescription = label
                    if (error != null) error(error)
                },
        )
        if (description != null) {
            KuiText(description, variant = KuiTextVariant.Caption, color = colors.mutedForeground)
        }
        if (error != null) {
            KuiText(error, variant = KuiTextVariant.Caption, color = colors.destructive)
        }
    }
}
