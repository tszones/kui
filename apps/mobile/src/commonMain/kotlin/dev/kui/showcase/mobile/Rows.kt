package dev.kui.showcase.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.icon.Eye
import dev.kui.components.icon.EyeOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.input.KuiPasswordKeyboardOptions
import dev.kui.components.label.KuiLabel
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.surface.KuiSurface
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiSpacing

/** Accent background while a row is pressed, hovered, or focused from a keyboard. */
internal fun Modifier.pressedBackground(source: InteractionSource, shape: Shape = RectangleShape) = composed {
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val color = if (pressed || hovered || focused) LocalKuiColors.current.accent else Color.Transparent
    background(color, shape)
}

/** Label above a control, with an optional error below it. */
@Composable
internal fun Field(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    error: String? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(LocalKuiSpacing.current.sm)) {
        KuiLabel(label, enabled = enabled)
        content()
        if (error != null) {
            KuiText(error, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.destructive)
        }
    }
}

/** Names a text field for accessibility services. */
internal fun Modifier.named(name: String) = semantics { contentDescription = name }

/**
 * Checkbox with a label. The row owns the toggle, so the label is clickable too. Rows are 40dp
 * high: 8dp apart, each one gets a 48dp touch target that does not overlap its neighbor's.
 */
@Composable
internal fun CheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .toggleable(checked, source, null, enabled, Role.Checkbox, onCheckedChange)
            .heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(checked, onCheckedChange = null, enabled = enabled, interactionSource = source)
        KuiLabel(label, enabled = enabled)
    }
}

@Composable
internal fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .selectable(selected, source, null, enabled, Role.RadioButton, onClick)
            .heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiRadioButton(selected, onClick = null, enabled = enabled, interactionSource = source)
        KuiLabel(label, enabled = enabled)
        trailing()
    }
}

/** Label on the left, switch on the right, as in a settings list. */
@Composable
internal fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(checked, source, null, enabled, Role.Switch, onCheckedChange)
            // Without it, TalkBack 15 does not say the new state after a double tap.
            .semantics { stateDescription = if (checked) "On" else "Off" }
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiLabel(label, Modifier.weight(1f), enabled = enabled)
        KuiSwitch(checked, onCheckedChange = null, enabled = enabled, interactionSource = source)
    }
}

/** One bordered, rounded group with a line between the rows. */
@Composable
internal fun <T> RowGroup(items: List<T>, modifier: Modifier = Modifier, row: @Composable (T) -> Unit) {
    KuiSurface(modifier.fillMaxWidth(), color = LocalKuiColors.current.background) {
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) KuiSeparator()
                row(item)
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    KuiText(
        text = text,
        modifier = modifier.padding(top = 24.dp, bottom = 12.dp).semantics { heading() },
        variant = KuiTextVariant.Title,
    )
}

/** Round avatar with initials. The name next to it is what accessibility services read. */
@Composable
internal fun Avatar(name: String, size: Dp = 40.dp) {
    val colors = LocalKuiColors.current
    Box(
        modifier = Modifier.size(size).background(colors.muted, CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        KuiText(
            text = name.split(' ').take(2).joinToString("") { it.take(1).uppercase() },
            variant = KuiTextVariant.Label,
            color = colors.mutedForeground,
        )
    }
}

/** Icon action at the end of a text field, such as "Show password". */
@Composable
internal fun FieldAction(name: String, icon: ImageVector, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            // The field pads its content by 12dp; this puts the icon at the same distance.
            .offset(x = 12.dp)
            .size(LocalKuiControlSizes.current.medium)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        KuiIcon(icon, contentDescription = null)
    }
}

/** Password field with a button that shows and hides the text. */
@Composable
internal fun RevealablePassword(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    error: String? = null,
    onSubmit: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    Field(label, error = error) {
        KuiPasswordInput(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.named(label),
            enabled = enabled,
            placeholder = placeholder,
            isError = error != null,
            errorDescription = error.orEmpty(),
            trailingIcon = {
                FieldAction(
                    name = if (visible) "Hide password" else "Show password",
                    icon = if (visible) KuiIcons.EyeOff else KuiIcons.Eye,
                    onClick = { visible = !visible },
                )
            },
            textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.System,
            keyboardOptions = KuiPasswordKeyboardOptions.copy(imeAction = imeAction),
            onKeyboardAction = onSubmit?.let { submit -> { submit() } },
        )
    }
}

@Composable
internal fun BadgeText(text: String) {
    KuiText(text, variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current)
}

internal fun String.isEmailAddress() = matches(Regex("""[^@\s]+@[^@\s]+\.[^@\s.]+"""))
