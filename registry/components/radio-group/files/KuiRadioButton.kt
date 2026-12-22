package dev.kui.components.radiogroup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween

/**
 * Radio button with a 16dp circle and an inner dot when selected.
 *
 * Controlled through [selected] and [onClick]. Uses `Modifier.selectable` with
 * [Role.RadioButton], draws a 2dp focus ring, and dims when [enabled] is false. When
 * [onClick] is `null` the button itself does not handle clicks.
 *
 * Place radio buttons inside [KuiRadioGroup] so the group semantics and vertical spacing
 * are provided. Pass an [interactionSource] to observe focus externally. No Material
 * dependency.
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
    val motion = LocalKuiMotion.current

    val fallbackSource = remember { MutableInteractionSource() }
    val resolvedSource = interactionSource ?: fallbackSource
    val focused by resolvedSource.collectIsFocusedAsState()

    val interactive = enabled && onClick != null
    val borderColor by animateColorAsState(
        targetValue = when {
            focused && interactive -> colors.ring
            selected -> colors.primary
            else -> colors.input
        },
        animationSpec = tween(durationMillis = if (interactive) motion.fastMillis else 0),
        label = "kui-radio-border",
    )
    val borderWidth = if (focused && interactive) 2.dp else 1.dp

    val baseModifier = modifier
        .size(16.dp)
        .alpha(if (enabled) 1f else 0.5f)
    val selectModifier = if (onClick != null) {
        Modifier.selectable(
            selected = selected,
            onClick = onClick,
            enabled = enabled,
            role = Role.RadioButton,
            interactionSource = resolvedSource,
        )
    } else {
        Modifier
    }

    Box(
        modifier = baseModifier
            .then(selectModifier)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .padding(1.dp)
                    .size(8.dp)
                    .background(colors.primary, CircleShape),
            )
        }
    }
}
