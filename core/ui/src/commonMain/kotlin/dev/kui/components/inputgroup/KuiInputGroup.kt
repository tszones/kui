package dev.kui.components.inputgroup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiTextFieldGroup
import dev.kui.components.input.LocalKuiTextFieldGroup
import dev.kui.components.input.LocalKuiTextFieldPlace
import dev.kui.components.input.kuiTextFieldLook
import dev.kui.components.input.kuiTextFieldTextStyle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing

/**
 * One frame around a text field and what belongs to it: text, icons, and buttons.
 *
 * ```
 * KuiInputGroup {
 *     KuiInputGroupText("https://")
 *     KuiInput(value = site, onValueChange = { site = it })
 *     KuiInputGroupButton(onClick = { site = "" }, contentDescription = "Clear") { KuiIcon(KuiIcons.X) }
 * }
 * ```
 *
 * The [KuiInput][dev.kui.components.input.KuiInput] or
 * [KuiPasswordInput][dev.kui.components.input.KuiPasswordInput] inside has no frame of its own and
 * takes the width that is left. The frame shows its focus and its error, and is dimmed when the
 * field is disabled. A click anywhere on the frame that is not on a button moves the focus to the field.
 *
 * @param modifier applied to the frame.
 * @param content one text field, and [KuiInputGroupText], [KuiInputGroupButton], and icons before
 *   and after it.
 */
@Composable
fun KuiInputGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val group = remember { KuiTextFieldGroup() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = LocalKuiControlSizes.current.medium)
            .kuiTextFieldLook(group.enabled, group.isError, group.focused)
            .pointerInput(group) {
                detectTapGestures { if (group.enabled) group.focus.requestFocus() }
            }
            .padding(horizontal = LocalKuiSpacing.current.md),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalKuiTextFieldGroup provides group,
            LocalKuiTextFieldPlace provides remember(group) { group.field(this) },
            LocalKuiContentColor provides LocalKuiColors.current.mutedForeground,
        ) {
            content()
        }
    }
}

/** Text before or after the field of a [KuiInputGroup], such as a currency, a unit, or `https://`. */
@Composable
fun KuiInputGroupText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.mutedForeground,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = kuiTextFieldTextStyle().copy(color = color),
        maxLines = 1,
    )
}

/**
 * Button in a [KuiInputGroup], as high as the frame allows. The focus goes to it with Tab, after or
 * before the field.
 *
 * @param onClick called for a click, a tap, Enter, and Space.
 * @param modifier applied to the button.
 * @param contentDescription what the button does, for accessibility services. Needed when [content]
 *   is only an icon.
 * @param enabled when false, the button is dimmed and cannot be focused.
 * @param content an icon or a short text. Icons are drawn in the color of the button.
 */
@Composable
fun KuiInputGroupButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current.sm
    val height = LocalKuiControlSizes.current.medium
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()
    val active = enabled && (hovered || pressed)
    // The whole height of the frame can be pressed, but there is space around what is drawn.
    Box(
        modifier = OutwardModifier
            .then(modifier)
            .height(height)
            .defaultMinSize(minWidth = height - Inset * 2)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .padding(vertical = Inset)
            .alpha(if (enabled) 1f else 0.5f)
            .kuiFocusRing(visible = focusVisible, color = colors.ring, cornerRadius = radius)
            .background(if (active) colors.accent else Color.Transparent, RoundedCornerShape(radius))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalKuiContentColor provides if (active) colors.accentForeground else colors.mutedForeground,
            content = content,
        )
    }
}

private val Inset = 4.dp

/** Moves both sides of a button out into the space next to it, because a button has space of its own around its icon. */
private val OutwardModifier = Modifier.layout { measurable, constraints ->
    val button = measurable.measure(constraints)
    val out = Inset.roundToPx()
    layout((button.width - out * 2).coerceAtLeast(0), button.height) { button.placeRelative(-out, 0) }
}
