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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
 * 16dp checkbox, controlled through [checked] and [onCheckedChange].
 *
 * To make a whole row clickable and give the checkbox a name for accessibility services, put
 * the toggle on the row, pass `onCheckedChange = null`, and share one interaction source so the
 * checkbox still shows keyboard focus:
 *
 * ```
 * val source = remember { MutableInteractionSource() }
 * Row(
 *     modifier = Modifier.toggleable(
 *         value = checked,
 *         interactionSource = source,
 *         indication = null,
 *         role = Role.Checkbox,
 *         onValueChange = { checked = it },
 *     ),
 *     horizontalArrangement = Arrangement.spacedBy(8.dp),
 *     verticalAlignment = Alignment.CenterVertically,
 * ) {
 *     KuiCheckbox(checked = checked, onCheckedChange = null, interactionSource = source)
 *     KuiLabel("Remember me")
 * }
 * ```
 *
 * @param checked whether the box is checked.
 * @param onCheckedChange called with the new value on click or Space. When null, the checkbox
 *   only draws its state: it has no click action, focus, or semantics of its own.
 * @param modifier applied to the checkbox.
 * @param enabled when false, the checkbox is dimmed and ignores input.
 * @param interactionSource where focus is observed. Pass the row's source when the row owns the
 *   toggle.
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
    val motion = LocalKuiMotion.current

    val fallbackSource = remember { MutableInteractionSource() }
    val resolvedSource = interactionSource ?: fallbackSource
    val focused by resolvedSource.collectIsFocusedAsState()
    val showFocus = focused && enabled

    // The full theme radius would turn a 16dp box into a circle that looks like a radio button.
    val cornerRadius = minOf(LocalKuiRadius.current.sm, 4.dp)
    val shape = RoundedCornerShape(cornerRadius)
    val backgroundColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.background,
        animationSpec = tween(durationMillis = if (enabled) motion.fastMillis else 0),
        label = "kui-checkbox-background",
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
                        role = Role.Checkbox,
                        onValueChange = onCheckedChange,
                    )
                } else {
                    Modifier
                },
            )
            .size(16.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .drawBehind {
                if (showFocus) {
                    // 2dp ring, 2dp outside the box, so the box keeps its own border.
                    val outset = 3.dp.toPx()
                    drawRoundRect(
                        color = colors.ring,
                        topLeft = Offset(-outset, -outset),
                        size = Size(size.width + outset * 2, size.height + outset * 2),
                        cornerRadius = CornerRadius(cornerRadius.toPx() + outset),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            .background(backgroundColor, shape)
            .border(1.dp, colors.primary, shape),
    ) {
        if (checked) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.52f)
                    lineTo(size.width * 0.4f, size.height * 0.78f)
                    lineTo(size.width * 0.88f, size.height * 0.24f)
                }
                drawPath(
                    path = path,
                    color = colors.primaryForeground,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}
