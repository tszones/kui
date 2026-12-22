package dev.kui.components.button

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.destructiveFill

/** Content color supplied to [content] inside [KuiButton]. */
val LocalKuiButtonContentColor = compositionLocalOf { Color.Unspecified }

/** Text style supplied to [KuiButtonText] inside [KuiButton]. */
val LocalKuiButtonTextStyle = compositionLocalOf { TextStyle.Default }

/**
 * Neutral action control.
 *
 * Draws its own background, border, radius, and content color from the active theme.
 * Supports [KuiButtonVariant] (Default, Secondary, Outline, Ghost, Destructive, Link),
 * [KuiButtonSize] (Small, Medium, Large, Icon), disabled, and loading states.
 *
 * When [loading] is true the button does not accept clicks, shows a spinner, and marks
 * itself busy for accessibility services. [content] is rendered inside the button;
 * use [KuiButtonText] or read [LocalKuiButtonContentColor] / [LocalKuiButtonTextStyle]
 * so custom content follows the variant's foreground color.
 *
 * Only Compose Runtime, Foundation, UI, and Animation are used. No Material dependency.
 */
@Composable
fun KuiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KuiButtonVariant = KuiButtonVariant.Default,
    size: KuiButtonSize = KuiButtonSize.Medium,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val motion = LocalKuiMotion.current

    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val interactive = enabled && !loading
    val shape = RoundedCornerShape(radius.md)

    val metrics = sizeMetrics(size, variant)
    val baseStyle = buttonStyle(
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
        label = "kui-button-background",
    )
    val contentColor by animateColorAsState(
        targetValue = baseStyle.content,
        animationSpec = tween(durationMillis = animationDelay),
        label = "kui-button-content",
    )
    val borderColor by animateColorAsState(
        targetValue = baseStyle.border,
        animationSpec = tween(durationMillis = animationDelay),
        label = "kui-button-border",
    )
    val borderWidth = when {
        focused -> 2.dp
        baseStyle.borderWidth > 0.dp -> baseStyle.borderWidth
        else -> 0.dp
    }

    val textStyle = TextStyle(
        color = contentColor,
        fontSize = metrics.fontSize,
        fontWeight = FontWeight.Medium,
        textDecoration = if (variant == KuiButtonVariant.Link && hovered && interactive) {
            TextDecoration.Underline
        } else {
            TextDecoration.None
        },
    )

    val alpha = if (interactive) 1f else 0.5f

    Box(
        modifier = modifier
            .alpha(alpha)
            .then(metrics.sizeModifier)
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
                if (loading) {
                    stateDescription = "Loading"
                }
            }
            .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalKuiButtonContentColor provides contentColor,
            LocalKuiButtonTextStyle provides textStyle,
        ) {
            if (loading) {
                if (size == KuiButtonSize.Icon) {
                    LoadingSpinner(color = contentColor, size = 16.dp)
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        LoadingSpinner(color = contentColor, size = 14.dp)
                        content()
                    }
                }
            } else {
                content()
            }
        }
    }
}

/** Minimal label for [KuiButton], aligned with the button's content color and typography. */
@Composable
fun KuiButtonText(
    text: String,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = LocalKuiButtonTextStyle.current.copy(
            color = LocalKuiButtonContentColor.current,
        ),
    )
}

private data class ButtonMetrics(
    val sizeModifier: Modifier,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val fontSize: TextUnit,
)

private data class ButtonStyle(
    val background: Color,
    val content: Color,
    val border: Color,
    val borderWidth: Dp,
)

private fun sizeMetrics(size: KuiButtonSize, variant: KuiButtonVariant): ButtonMetrics {
    if (variant == KuiButtonVariant.Link) {
        return ButtonMetrics(
            sizeModifier = Modifier.wrapContentHeight(),
            horizontalPadding = 0.dp,
            verticalPadding = 4.dp,
            fontSize = when (size) {
                KuiButtonSize.Small -> 12.sp
                KuiButtonSize.Medium -> 14.sp
                KuiButtonSize.Large -> 14.sp
                KuiButtonSize.Icon -> 14.sp
            },
        )
    }
    return when (size) {
        KuiButtonSize.Small -> ButtonMetrics(
            sizeModifier = Modifier.height(32.dp),
            horizontalPadding = 12.dp,
            verticalPadding = 0.dp,
            fontSize = 12.sp,
        )
        KuiButtonSize.Medium -> ButtonMetrics(
            sizeModifier = Modifier.height(36.dp),
            horizontalPadding = 16.dp,
            verticalPadding = 0.dp,
            fontSize = 14.sp,
        )
        KuiButtonSize.Large -> ButtonMetrics(
            sizeModifier = Modifier.height(40.dp),
            horizontalPadding = 24.dp,
            verticalPadding = 0.dp,
            fontSize = 14.sp,
        )
        KuiButtonSize.Icon -> ButtonMetrics(
            sizeModifier = Modifier.size(36.dp),
            horizontalPadding = 0.dp,
            verticalPadding = 0.dp,
            fontSize = 14.sp,
        )
    }
}

private fun buttonStyle(
    variant: KuiButtonVariant,
    colors: dev.kui.theme.KuiColors,
    hovered: Boolean,
    pressed: Boolean,
    focused: Boolean,
): ButtonStyle {
    val transparent = Color.Transparent
    val base = when (variant) {
        KuiButtonVariant.Default -> ButtonStyle(
            background = colors.primary,
            content = colors.primaryForeground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiButtonVariant.Secondary -> ButtonStyle(
            background = colors.secondary,
            content = colors.secondaryForeground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiButtonVariant.Outline -> ButtonStyle(
            background = colors.background,
            content = colors.foreground,
            border = colors.input,
            borderWidth = 1.dp,
        )
        KuiButtonVariant.Ghost -> ButtonStyle(
            background = transparent,
            content = colors.foreground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiButtonVariant.Destructive -> ButtonStyle(
            background = colors.destructiveFill,
            content = colors.destructiveForeground,
            border = transparent,
            borderWidth = 0.dp,
        )
        KuiButtonVariant.Link -> ButtonStyle(
            background = transparent,
            content = colors.primary,
            border = transparent,
            borderWidth = 0.dp,
        )
    }

    val styled = when (variant) {
        KuiButtonVariant.Default -> when {
            pressed -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.8f))
            hovered -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.9f))
            else -> base
        }
        KuiButtonVariant.Destructive -> when {
            // At 80% the label falls just below 4.5:1 on a white background.
            pressed -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.82f))
            hovered -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.9f))
            else -> base
        }
        KuiButtonVariant.Secondary -> when {
            pressed -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.7f))
            hovered -> base.copy(background = base.background.copy(alpha = base.background.alpha * 0.8f))
            else -> base
        }
        KuiButtonVariant.Outline,
        KuiButtonVariant.Ghost,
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
        KuiButtonVariant.Link -> base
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
    val transition = rememberInfiniteTransition(label = "kui-button-spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "kui-button-spinner-angle",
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
