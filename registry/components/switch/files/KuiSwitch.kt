package dev.kui.components.switch

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * 36x20dp on/off switch, controlled through [checked] and [onCheckedChange].
 *
 * The thumb and colors animate with [dev.kui.theme.KuiMotion] durations; provide
 * `KuiMotion(fastMillis = 0, baseMillis = 0)` to turn the animation off. Android's system-wide
 * animation scale is respected by Compose itself.
 *
 * To make a whole row clickable and give the switch a name for accessibility services, put the
 * toggle on the row, pass `onCheckedChange = null`, and share one interaction source so the
 * switch still shows keyboard focus:
 *
 * ```
 * val source = remember { MutableInteractionSource() }
 * Row(
 *     modifier = Modifier.toggleable(
 *         value = checked,
 *         interactionSource = source,
 *         indication = null,
 *         role = Role.Switch,
 *         onValueChange = { checked = it },
 *     ),
 *     horizontalArrangement = Arrangement.spacedBy(8.dp),
 *     verticalAlignment = Alignment.CenterVertically,
 * ) {
 *     KuiSwitch(checked = checked, onCheckedChange = null, interactionSource = source)
 *     KuiLabel("Notifications")
 * }
 * ```
 *
 * @param checked whether the switch is on.
 * @param onCheckedChange called with the new value on click or Space. When null, the switch
 *   only draws its state: it has no click action, focus, or semantics of its own.
 * @param modifier applied to the switch.
 * @param enabled when false, the switch is dimmed and ignores input.
 * @param interactionSource where focus is observed. Pass the row's source when the row owns the
 *   toggle.
 */
@Composable
fun KuiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = LocalKuiColors.current
    val motion = LocalKuiMotion.current

    val fallbackSource = remember { MutableInteractionSource() }
    val resolvedSource = interactionSource ?: fallbackSource
    val focused by resolvedSource.collectIsFocusedAsState()
    val showFocus = focused && enabled

    val colorSpec = tween<Color>(
        durationMillis = if (enabled) motion.fastMillis else 0,
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.input,
        animationSpec = colorSpec,
        label = "kui-switch-track",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.mutedForeground,
        animationSpec = colorSpec,
        label = "kui-switch-border",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.primaryForeground else colors.mutedForeground,
        animationSpec = colorSpec,
        label = "kui-switch-thumb-color",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 19.dp else 3.dp,
        animationSpec = tween(durationMillis = if (enabled) motion.baseMillis else 0),
        label = "kui-switch-thumb",
    )

    Box(
        modifier = modifier
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(
                        value = checked,
                        interactionSource = resolvedSource,
                        indication = null,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = onCheckedChange,
                    )
                } else {
                    Modifier
                },
            )
            .size(width = 36.dp, height = 20.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .drawBehind {
                if (showFocus) {
                    // 2dp ring, 2dp outside the track, so the track keeps its own border.
                    val outset = 3.dp.toPx()
                    drawRoundRect(
                        color = colors.ring,
                        topLeft = Offset(-outset, -outset),
                        size = Size(size.width + outset * 2, size.height + outset * 2),
                        cornerRadius = CornerRadius(size.height / 2 + outset),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            .background(trackColor, CircleShape)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(14.dp)
                .background(thumbColor, CircleShape),
        )
    }
}
