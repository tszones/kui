package dev.kui.components.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography

/**
 * Single-line text input built on Foundation [BasicTextField].
 *
 * Draws its own background, 1dp border, radius, and focus ring from the active theme.
 * Height matches the Medium button (36dp). Supports [placeholder], [leadingIcon],
 * [trailingIcon], disabled, read-only, and error states, plus platform keyboard options
 * and actions. The cursor and text selection colors come from the theme.
 *
 * When focused, the border becomes a 2dp ring ([dev.kui.theme.KuiColors.ring]); when
 * [isError] is true the border and focus ring use
 * [dev.kui.theme.KuiColors.destructive]. When [enabled] is false the input is dimmed and
 * ignores input. [readOnly] shows the value but rejects edits.
 *
 * Pass your own [interactionSource] to observe focus externally; otherwise an internal
 * instance is created. No Material dependency.
 */
@Composable
fun KuiInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val motion = LocalKuiMotion.current

    val fallbackSource = remember { MutableInteractionSource() }
    val resolvedSource = interactionSource ?: fallbackSource
    val focused by resolvedSource.collectIsFocusedAsState()

    val interactive = enabled
    val shape = RoundedCornerShape(radius.md)
    val baseBorder = if (isError) colors.destructive else colors.input
    val targetBorder = when {
        !interactive -> baseBorder
        isError -> colors.destructive
        focused -> colors.ring
        else -> baseBorder
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(durationMillis = if (interactive) motion.fastMillis else 0),
        label = "kui-input-border",
    )
    val borderWidth = if (focused && interactive) 2.dp else 1.dp

    val textStyle = LocalKuiTypography.current.body.copy(
        color = colors.foreground,
    )
    val selectionColors = TextSelectionColors(
        handleColor = colors.primary,
        backgroundColor = colors.primary.copy(alpha = 0.2f),
    )

    CompositionLocalProvider(LocalTextSelectionColors provides selectionColors) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(36.dp)
                .alpha(if (interactive) 1f else 0.5f)
                .background(colors.background, shape)
                .border(borderWidth, borderColor, shape)
                .then(
                    if (isError) Modifier.semantics { error("Invalid input") } else Modifier,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                readOnly = readOnly,
                singleLine = true,
                textStyle = textStyle,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                interactionSource = resolvedSource,
                cursorBrush = SolidColor(colors.foreground),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (leadingIcon != null) {
                            leadingIcon()
                            Spacer(Modifier.width(spacing.sm))
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (value.isEmpty() && placeholder != null) {
                                KuiText(
                                    text = placeholder,
                                    variant = KuiTextVariant.Body,
                                    color = colors.mutedForeground,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                        if (trailingIcon != null) {
                            Spacer(Modifier.width(spacing.sm))
                            trailingIcon()
                        }
                    }
                },
            )
        }
    }
}
