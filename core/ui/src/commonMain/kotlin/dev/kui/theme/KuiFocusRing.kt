package dev.kui.theme

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 2dp focus ring around a control, with a gap that shows what is behind the control.
 *
 * Because of the gap the ring is seen against the page and not against the control, so one
 * [color] works around a black button, a red button, and a white text field.
 *
 * The ring takes no space in the layout. It reaches 4dp out of the control: put this modifier
 * before any `clip`, and leave that much room at the edge of a container that clips.
 *
 * @param visible whether to draw the ring. Buttons and toggles use [collectIsFocusVisibleAsState];
 *   text fields always show their focus.
 * @param color usually [KuiColors.ring].
 * @param cornerRadius corner radius of the control itself. For a circle, half its size.
 */
fun Modifier.kuiFocusRing(visible: Boolean, color: Color, cornerRadius: Dp): Modifier =
    if (!visible) {
        this
    } else {
        drawBehind {
            // The stroke is centered on its path: 2dp of gap and half of the 2dp ring.
            val outset = 3.dp.toPx()
            drawRoundRect(
                color = color,
                topLeft = Offset(-outset, -outset),
                size = Size(size.width + outset * 2, size.height + outset * 2),
                cornerRadius = CornerRadius(cornerRadius.toPx() + outset),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }

/**
 * Whether a control has focus and should show it, like `:focus-visible` in CSS.
 *
 * On the desktop a mouse click also moves focus to a button. Someone who clicks knows where they
 * are, so this stays false until focus arrives without a press, for example with Tab.
 */
@Composable
fun InteractionSource.collectIsFocusVisibleAsState(): State<Boolean> {
    val visible = remember(this) { mutableStateOf(false) }
    LaunchedEffect(this) {
        var presses = 0
        var show: Job? = null
        interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    presses++
                    show?.cancel()
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> presses--
                // A click reports focus and press in the same frame, in either order.
                is FocusInteraction.Focus -> if (presses == 0) {
                    show = launch {
                        withFrameNanos { }
                        visible.value = true
                    }
                }
                is FocusInteraction.Unfocus -> {
                    show?.cancel()
                    visible.value = false
                }
            }
        }
    }
    return visible
}
