package dev.kui.components.checkbox

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius

/**
 * Checkbox with a 16dp square box and a Canvas-drawn check mark.
 *
 * Controlled through [checked] and [onCheckedChange]. The box has a small theme radius,
 * fills with [dev.kui.theme.KuiColors.primary] when checked, and draws its check mark in
 * [dev.kui.theme.KuiColors.primaryForeground] without any icon library.
 *
 * Uses `Modifier.toggleable` with [Role.Checkbox], exposes focus feedback through a 2dp
 * ring, and dims when [enabled] is false. When [onCheckedChange] is `null` the checkbox
 * itself is not interactive, which lets a parent row own the toggle behavior.
 *
 * Pass an [interactionSource] to observe focus/hover externally. No Material dependency.
 */
@Composable
fun KuiCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val motion = LocalKuiMotion.current

    val fallbackSource = remember { MutableInteractionSource() }
    val resolvedSource = interactionSource ?: fallbackSource
    val focused by resolvedSource.collectIsFocusedAsState()

    val interactive = enabled && onCheckedChange != null
    val shape = RoundedCornerShape(radius.sm)
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.background,
        animationSpec = tween(durationMillis = if (interactive) motion.fastMillis else 0),
        label = "kui-checkbox-background",
    )
    val borderColor = when {
        focused && interactive -> colors.ring
        checked -> colors.primary
        else -> colors.input
    }
    val borderWidth = if (focused && interactive) 2.dp else 1.dp

    val baseModifier = modifier
        .size(16.dp)
        .alpha(if (enabled) 1f else 0.5f)
    val togglingModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            onValueChange = onCheckedChange,
            enabled = enabled,
            role = Role.Checkbox,
            interactionSource = resolvedSource,
        )
    } else {
        Modifier
    }

    Box(
        modifier = baseModifier
            .then(togglingModifier)
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, shape),
    ) {
        if (checked) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val strokeWidth = 1.5.dp.toPx()
                val path = Path().apply {
                    val w = size.width
                    val h = size.height
                    moveTo(w * 0.14f, h * 0.52f)
                    lineTo(w * 0.4f, h * 0.78f)
                    lineTo(w * 0.88f, h * 0.24f)
                }
                drawPath(
                    path = path,
                    color = colors.primaryForeground,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}
