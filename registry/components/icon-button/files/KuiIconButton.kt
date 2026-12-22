package dev.kui.components.iconbutton

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.destructiveFill

/** Content color supplied to [content] inside [KuiIconButton]. */
val LocalKuiIconButtonContentColor = compositionLocalOf { Color.Unspecified }

/**
 * Square button for a single icon or compact glyph.
 *
 * [contentDescription] is required and exposed to accessibility services. Supports
 * [KuiIconButtonVariant] (Default, Secondary, Outline, Ghost, Destructive),
 * [KuiIconButtonSize] (Small, Medium, Large), disabled, and loading states. When
 * [loading] is true the button ignores clicks, draws a spinner, and reports busy.
 *
 * The content slot is a plain composable; Kui does not bundle an icon library.
 * Read [LocalKuiIconButtonContentColor] inside the slot to follow the variant color.
 */
@Composable
fun KuiIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiIconButtonVariant = KuiIconButtonVariant.Default,
    size: KuiIconButtonSize = KuiIconButtonSize.Medium,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val motion = LocalKuiMotion.current

    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val interactive = enabled && !loading
    val shape = RoundedCornerShape(radius.md)
    val dimension = when (size) {
        KuiIconButtonSize.Small -> 32.dp
        KuiIconButtonSize.Medium -> 36.dp
        KuiIconButtonSize.Large -> 40.dp
    }
    val spinnerSize = when (size) {
        KuiIconButtonSize.Small -> 14.dp
        KuiIconButtonSize.Medium -> 16.dp
        KuiIconButtonSize.Large -> 18.dp
    }

    val baseStyle = iconButtonStyle(
        variant = variant,
        colors = colors,
        hovered = hovered && interactive,
        pressed = pressed && interactive,
        focused = focused,
    )

    val animationDelay = if (interactive) motion.fastMillis else 0
    val backgroundColor by animateColorAsState(
        targetValue = baseStyle.background,
        animationSpec = tween(durationMillis = animationDelay),
        label = "kui-icon-button-background",
    )
    val contentColor by animateColorAsState(
        targetValue = baseStyle.content,
        animationSpec = tween(durationMillis = animationDelay),
        label = "kui-icon-button-content",
    )
    val borderColor by animateColorAsState(
        targetValue = baseStyle.border,
        animationSpec = tween(durationMillis = animationDelay),
        label = "kui-icon-button-border",
    )
    val borderWidth = when {
        focused -> 2.dp
        baseStyle.borderWidth > 0.dp -> baseStyle.borderWidth
        else -> 0.dp
    }

    Box(
        modifier = modifier
            .alpha(if (interactive) 1f else 0.5f)
            .size(dimension)
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                if (loading) {
                    stateDescription = "Loading"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalKuiIconButtonContentColor provides contentColor) {
            if (loading) {
                LoadingSpinner(color = contentColor, size = spinnerSize)
            } else {
                content()
            }
        }
    }
}

private data class IconButtonStyle(
    val background: Color,
    val content: Color,
    val border: Color,
    val borderWidth: Dp,
)

private fun iconButtonStyle(
    variant: KuiIconButtonVariant,
    colors: dev.kui.theme.KuiColors,
    hovered: Boolean,
    pressed: Boolean,
    focused: Boolean,
): IconButtonStyle {
    val transparent = Color.Transparent
    val base = when (variant) {
        KuiIconButtonVariant.Default -> IconButtonStyle(
            background = colors.primary,
            content = colors.primaryForeground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiIconButtonVariant.Secondary -> IconButtonStyle(
            background = colors.secondary,
            content = colors.secondaryForeground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiIconButtonVariant.Outline -> IconButtonStyle(
            background = colors.background,
            content = colors.foreground,
            border = colors.input,
            borderWidth = 1.dp,
        )
        KuiIconButtonVariant.Ghost -> IconButtonStyle(
            background = transparent,
            content = colors.foreground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiIconButtonVariant.Destructive -> IconButtonStyle(
            background = colors.destructiveFill,
            content = colors.destructiveForeground,
            border = transparent,
            borderWidth = 0.dp,
        )
    }

    val styled = when (variant) {
        KuiIconButtonVariant.Default -> when {
            pressed -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.8f))
            hovered -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.9f))
            else -> base
        }
        KuiIconButtonVariant.Destructive -> when {
            // At 80% the label falls just below 4.5:1 on a white background.
            pressed -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.82f))
            hovered -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.9f))
            else -> base
        }
        KuiIconButtonVariant.Secondary -> when {
            pressed -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.7f))
            hovered -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.8f))
            else -> base
        }
        KuiIconButtonVariant.Outline,
        KuiIconButtonVariant.Ghost,
        -> when {
            pressed -> base.copy(
                background = colors.accent,
                content = colors.accentForeground,
            )
            hovered -> base.copy(
                background = colors.accent,
                content = colors.accentForeground,
            )
            else -> base
        }
    }

    return if (focused) {
        styled.copy(border = colors.ring, borderWidth = 2.dp)
    } else {
        styled
    }
}

@Composable
private fun LoadingSpinner(
    color: Color,
    size: Dp,
) {
    val transition = rememberInfiniteTransition(label = "kui-icon-button-spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "kui-icon-button-spinner-angle",
    )

    Canvas(modifier = Modifier.size(size)) {
        val strokeWidth = 2.dp.toPx()
        val radius = (this.size.minDimension - strokeWidth) / 2f
        val topLeft = Offset(
            (this.size.width - radius * 2f) / 2f,
            (this.size.height - radius * 2f) / 2f,
        )
        val arcSize = Size(radius * 2f, radius * 2f)
        drawArc(
            color = color.copy(alpha = color.alpha * 0.35f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth),
        )
        drawArc(
            color = color,
            startAngle = angle - 90f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}
