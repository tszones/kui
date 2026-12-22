package dev.kui.components.textarea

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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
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
 * Multi-line text input built on Foundation [BasicTextField].
 *
 * Shares the visual language of `KuiInput`: theme background, 1dp border, radius, theme
 * cursor and selection colors, a 2dp focus ring, and destructive border when [isError] is
 * true. Height is driven by [minLines] and grows up to [maxLines]. Supports [placeholder],
 * [leadingIcon], [trailingIcon], disabled, read-only, keyboard options, and actions.
 *
 * [enabled] false dims the field and rejects input; [readOnly] displays the value without
 * allowing edits. Pass your own [interactionSource] to observe focus externally.
 * No Material dependency.
 */
@Composable
fun KuiTextarea(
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
    minLines: Int = 3,
    maxLines: Int = Int.MAX_VALUE,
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
        label = "kui-textarea-border",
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
                .alpha(if (interactive) 1f else 0.5f)
                .background(colors.background, shape)
                .border(borderWidth, borderColor, shape)
                .then(
                    if (isError) Modifier.semantics { error("Invalid input") } else Modifier,
                ),
            contentAlignment = Alignment.TopStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                readOnly = readOnly,
                singleLine = false,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = textStyle,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                interactionSource = resolvedSource,
                cursorBrush = SolidColor(colors.foreground),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(spacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        if (leadingIcon != null) {
                            leadingIcon()
                            Spacer(Modifier.width(spacing.sm))
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                        ) {
                            if (value.isEmpty() && placeholder != null) {
                                KuiText(
                                    text = placeholder,
                                    variant = KuiTextVariant.Body,
                                    color = colors.mutedForeground,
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
