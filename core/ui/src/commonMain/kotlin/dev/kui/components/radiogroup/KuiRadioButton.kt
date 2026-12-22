package dev.kui.components.radiogroup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors

/**
 * 16dp radio button, controlled through [selected] and [onClick]. Place it inside
 * [KuiRadioGroup].
 *
 * To make a whole row clickable and give the option a name for accessibility services, put the
 * selection on the row, pass `onClick = null`, and share one interaction source so the radio
 * button still shows keyboard focus:
 *
 * ```
 * KuiRadioGroup {
 *     options.forEach { option ->
 *         val source = remember { MutableInteractionSource() }
 *         Row(
 *             modifier = Modifier.selectable(
 *                 selected = option == current,
 *                 interactionSource = source,
 *                 indication = null,
 *                 role = Role.RadioButton,
 *                 onClick = { current = option },
 *             ),
 *             horizontalArrangement = Arrangement.spacedBy(8.dp),
 *             verticalAlignment = Alignment.CenterVertically,
 *         ) {
 *             KuiRadioButton(
 *                 selected = option == current,
 *                 onClick = null,
 *                 interactionSource = source,
 *             )
 *             KuiLabel(option)
 *         }
 *     }
 * }
 * ```
 *
 * @param selected whether this option is selected.
 * @param onClick called on click or Space. When null, the radio button only draws its state: it
 *   has no click action, focus, or semantics of its own.
 * @param modifier applied to the radio button.
 * @param enabled when false, the radio button is dimmed and ignores input.
 * @param interactionSource where focus is observed. Pass the row's source when the row owns the
 *   selection.
 */
@Composable
fun KuiRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = LocalKuiColors.current

    val fallbackSource = remember { MutableInteractionSource() }
    val resolvedSource = interactionSource ?: fallbackSource
    val focused by resolvedSource.collectIsFocusedAsState()
    val showFocus = focused && enabled

    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.selectable(
                        selected = selected,
                        interactionSource = resolvedSource,
                        indication = null,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .size(16.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .drawBehind {
                if (showFocus) {
                    // 2dp ring, 2dp outside the circle, so the circle keeps its own border.
                    drawCircle(
                        color = colors.ring,
                        radius = size.minDimension / 2 + 3.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            .background(colors.background, CircleShape)
            .border(1.dp, colors.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(Modifier.size(8.dp).background(colors.primary, CircleShape))
        }
    }
}
