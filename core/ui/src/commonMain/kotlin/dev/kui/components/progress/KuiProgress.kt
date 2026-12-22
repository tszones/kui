package dev.kui.components.progress

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * Horizontal progress bar for work of known length. For unknown length use a spinner.
 *
 * Fills the available width and is 8dp tall. Changes animate over
 * [dev.kui.theme.KuiMotion.baseMillis]; `KuiMotion(baseMillis = 0)` turns that off. The bar
 * grows from the right in right-to-left layouts.
 *
 * Accessibility services read the value as a percentage. Say what is progressing:
 * `Modifier.semantics { contentDescription = "Upload" }`.
 *
 * @param progress from 0 to 1. Values outside are clamped, and NaN, the result of dividing zero
 *   by zero, counts as 0.
 * @param modifier applied to the bar.
 */
@Composable
fun KuiProgress(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuiColors.current
    val motion = LocalKuiMotion.current

    val value = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    val drawn by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = motion.baseMillis),
        label = "kui-progress",
    )

    Box(
        modifier = modifier
            .progressSemantics(value)
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(colors.primary.copy(alpha = colors.primary.alpha * 0.2f))
            .drawBehind {
                // A full-width bar slides in and the clip cuts it, so its end is always round.
                val hidden = size.width * (1f - drawn)
                drawRoundRect(
                    color = colors.primary,
                    topLeft = Offset(if (layoutDirection == LayoutDirection.Rtl) hidden else -hidden, 0f),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            },
    )
}
