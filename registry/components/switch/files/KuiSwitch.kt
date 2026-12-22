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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * On/off switch with a 36x20dp track and a 16dp thumb.
 *
 * Controlled through [checked] and [onCheckedChange]. The track uses
 * [dev.kui.theme.KuiColors.primary] when on and [dev.kui.theme.KuiColors.input] when off;
 * the thumb uses [dev.kui.theme.KuiColors.background]. Thumb travel and color changes are
 * animated with durations from [dev.kui.theme.LocalKuiMotion].
 *
 * Uses `Modifier.toggleable` with [Role.Switch], draws a 2dp focus ring, and dims when
 * [enabled] is false. The component is not interactive when [onCheckedChange] is `null`.
 * Pass an [interactionSource] to observe focus externally. No Material dependency.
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

    val interactive = enabled && onCheckedChange != null
    val trackShape = RoundedCornerShape(50)
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.input,
        animationSpec = tween(durationMillis = if (interactive) motion.fastMillis else 0),
        label = "kui-switch-track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(durationMillis = if (interactive) motion.baseMillis else 0),
        label = "kui-switch-thumb",
    )
    val borderColor = if (focused && interactive) colors.ring else trackColor
    val borderWidth = if (focused && interactive) 2.dp else 0.dp

    val baseModifier = modifier
        .size(width = 36.dp, height = 20.dp)
        .alpha(if (enabled) 1f else 0.5f)
    val togglingModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            onValueChange = onCheckedChange,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = resolvedSource,
        )
    } else {
        Modifier
    }

    Box(
        modifier = baseModifier
            .then(togglingModifier)
            .background(trackColor, trackShape)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, trackShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .background(colors.background, CircleShape),
        )
    }
}
