package dev.kui.components.accordion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.kui.components.collapsible.KuiCollapsible
import dev.kui.components.collapsible.kuiExpands
import dev.kui.components.rovingfocus.KuiRovingKeys
import dev.kui.components.rovingfocus.kuiRovingFocusGroup
import dev.kui.components.rovingfocus.kuiRovingFocusItem
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing

/**
 * A list of titles that each show or hide a section.
 *
 * You decide how many can be open. For one at a time, keep which one it is:
 *
 * ```
 * var open by rememberSaveable { mutableStateOf<String?>("shipping") }
 *
 * KuiAccordion {
 *     for (question in questions) {
 *         KuiAccordionItem(
 *             open = open == question.id,
 *             onOpenChange = { open = if (it) question.id else null },
 *             title = question.title,
 *         ) { KuiText(question.answer) }
 *     }
 * }
 * ```
 *
 * For several at once, keep a set, or a state in each item.
 *
 * Tab goes from title to title and through what is open. On a title, the up and down arrow keys,
 * Home, and End move between the titles.
 *
 * @param modifier applied to the list.
 * @param content one [KuiAccordionItem] for each section.
 */
@Composable
fun KuiAccordion(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().kuiRovingFocusGroup(KuiRovingKeys.UpDown, oneStop = false)) { content() }
}

/**
 * One section of a [KuiAccordion]: a title that shows and hides [content].
 *
 * The title is a heading and a button that is expanded or collapsed for accessibility services.
 * While the section is closed, they and the keyboard do not find what is in it, and what it keeps
 * with `rememberSaveable` comes back.
 *
 * @param open whether the section is shown.
 * @param onOpenChange called with the new state on click, Enter, or Space.
 * @param title the title. It wraps when it is long.
 * @param modifier applied to the section with its title.
 * @param enabled when false, the title is dimmed and ignores input.
 * @param content the section.
 */
@Composable
fun KuiAccordionItem(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()
    val turn by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(LocalKuiMotion.current.baseMillis),
        label = "kui-accordion-chevron",
    )

    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val line = 1.dp.roundToPx().toFloat()
                drawRect(colors.border, Offset(0f, size.height - line), Size(size.width, line))
            }
            .padding(bottom = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .kuiFocusRing(focusVisible && enabled, colors.ring, LocalKuiRadius.current.sm)
                .alpha(if (enabled) 1f else 0.5f)
                .kuiRovingFocusItem(selected = false, enabled = enabled)
                .clickable(source, indication = null, enabled = enabled, role = Role.Button) { onOpenChange(!open) }
                .then(if (enabled) Modifier.kuiExpands(open, onOpenChange) else Modifier)
                .semantics { heading() }
                .heightIn(min = 48.dp)
                .padding(vertical = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = title,
                modifier = Modifier.weight(1f),
                style = LocalKuiTypography.current.label.copy(
                    color = colors.foreground,
                    textDecoration = if (hovered && enabled) TextDecoration.Underline else null,
                ),
            )
            val color = colors.mutedForeground
            Canvas(Modifier.size(16.dp).graphicsLayer { rotationZ = turn }) {
                val path = Path().apply {
                    moveTo(4.dp.toPx(), 6.dp.toPx())
                    lineTo(8.dp.toPx(), 10.dp.toPx())
                    lineTo(12.dp.toPx(), 6.dp.toPx())
                }
                drawPath(path, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        KuiCollapsible(open) {
            // At the top, room for the focus ring of the title.
            Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = spacing.lg)) { content() }
        }
    }
}
