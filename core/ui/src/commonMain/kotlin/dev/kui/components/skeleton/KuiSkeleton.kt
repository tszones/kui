package dev.kui.components.skeleton

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius

/**
 * Placeholder for content that is still loading.
 *
 * It has no size of its own: set width and height through [modifier] to match the content it
 * stands for. It fades to half opacity and back every two seconds; with
 * `KuiMotion(baseMillis = 0)` it stays still.
 *
 * Skeletons have nothing to announce, so accessibility services skip them. Describe the loading area
 * once, on the container: `Modifier.semantics { contentDescription = "Loading messages" }`.
 *
 * @param modifier applied to the block.
 * @param shape outline of the block, for example `CircleShape` for an avatar.
 */
@Composable
fun KuiSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LocalKuiRadius.current.md),
) {
    val animated = LocalKuiMotion.current.baseMillis > 0
    val opacity by if (animated) {
        rememberInfiniteTransition(label = "kui-skeleton").animateFloat(
            initialValue = 1f,
            targetValue = 0.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "kui-skeleton-opacity",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    val color = LocalKuiColors.current.mutedForeground
    Box(
        modifier = modifier
            .graphicsLayer { alpha = opacity }
            .background(color.copy(alpha = color.alpha * 0.25f), shape),
    )
}
