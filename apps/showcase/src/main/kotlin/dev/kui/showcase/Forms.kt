package dev.kui.showcase

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.radiogroup.KuiRadioGroup
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.textarea.KuiTextarea
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing

/** Email, masked password, and "Remember me". Enter in the password field submits. */
@Composable
internal fun SignInForm(onSubmit: (String) -> Unit, modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }
    val submit = { onSubmit("Signed in as ${email.ifEmpty { "(empty)" }}, remember me: $rememberMe.") }

    KuiCard(modifier = modifier) {
        KuiCardHeader {
            KuiCardTitle("Sign in")
            KuiCardDescription("Enter your email and password to continue.")
        }
        KuiCardContent {
            Column(verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.lg)) {
                Field("Email") {
                    KuiInput(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.semantics { contentDescription = "Email" },
                        placeholder = "you@example.com",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    )
                }
                Field("Password") {
                    KuiPasswordInput(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.semantics { contentDescription = "Password" },
                        placeholder = "Your password",
                        onKeyboardAction = { submit() },
                    )
                }
                CheckboxRow("Remember me", rememberMe, { rememberMe = it })
            }
        }
        KuiCardFooter {
            KuiButton(onClick = submit, modifier = Modifier.fillMaxWidth()) {
                KuiButtonText("Sign in")
            }
        }
    }
}

/** Plan radio group, notifications switch, and notes. */
@Composable
internal fun PreferencesForm(onSave: (String) -> Unit, modifier: Modifier = Modifier) {
    var plan by remember { mutableStateOf("Pro") }
    var notifications by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    KuiCard(modifier = modifier) {
        KuiCardHeader {
            KuiCardTitle("Preferences")
            KuiCardDescription("Choose a plan and how we contact you.")
        }
        KuiCardContent {
            Column(verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.lg)) {
                Field("Plan") {
                    KuiRadioGroup(Modifier.semantics { contentDescription = "Plan" }) {
                        listOf("Free", "Pro", "Team").forEach { option ->
                            RadioRow(option, selected = plan == option, onClick = { plan = option })
                        }
                    }
                }
                SwitchRow("Email notifications", notifications, { notifications = it })
                Field("Notes") {
                    KuiTextarea(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier.semantics { contentDescription = "Notes" },
                        placeholder = "Anything we should know?",
                        maxLines = 6,
                    )
                }
            }
        }
        KuiCardFooter {
            KuiButton(
                onClick = {
                    onSave("Saved: plan $plan, notifications $notifications, notes ${notes.length} characters.")
                },
            ) {
                KuiButtonText("Save preferences")
            }
        }
    }
}

/** Every form control in its default, selected, disabled, read-only, and error states. */
@Composable
internal fun FormControlStates() {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    var text by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("kotlin.ui") }
    var invalid by remember { mutableStateOf("not-an-email") }
    var notes by remember { mutableStateOf("") }
    var checkedOn by remember { mutableStateOf(true) }
    var checkedOff by remember { mutableStateOf(false) }
    var switchOn by remember { mutableStateOf(true) }
    var switchOff by remember { mutableStateOf(false) }
    var option by remember { mutableStateOf("Selected") }

    Row(horizontalArrangement = Arrangement.spacedBy(spacing.xl)) {
        Column(Modifier.width(300.dp), Arrangement.spacedBy(spacing.lg)) {
            Field("Default") {
                KuiInput(value = text, onValueChange = { text = it }, placeholder = "Placeholder")
            }
            Field("Leading icon") {
                KuiInput(
                    value = handle,
                    onValueChange = { handle = it },
                    leadingIcon = { KuiText("@", color = colors.mutedForeground) },
                )
            }
            Field("Error") {
                KuiInput(
                    value = invalid,
                    onValueChange = { invalid = it },
                    isError = '@' !in invalid,
                    errorDescription = "Enter a valid email address",
                )
            }
        }
        Column(Modifier.width(300.dp), Arrangement.spacedBy(spacing.lg)) {
            Field("Disabled", enabled = false) {
                KuiInput(value = "Disabled value", onValueChange = {}, enabled = false)
            }
            Field("Read-only") {
                KuiInput(value = "Read-only value", onValueChange = {}, readOnly = true)
            }
            Field("Textarea") {
                KuiTextarea(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "Grows from 2 to 4 lines",
                    minLines = 2,
                    maxLines = 4,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xl)) {
                Field("Checkbox") {
                    CheckboxRow("Checked", checkedOn, { checkedOn = it })
                    CheckboxRow("Unchecked", checkedOff, { checkedOff = it })
                    CheckboxRow("Disabled", true, {}, enabled = false)
                    CheckboxRow("Disabled", false, {}, enabled = false)
                }
                Field("Switch") {
                    SwitchRow("On", switchOn, { switchOn = it })
                    SwitchRow("Off", switchOff, { switchOff = it })
                    SwitchRow("Disabled", true, {}, enabled = false)
                    SwitchRow("Disabled", false, {}, enabled = false)
                }
            }
            Field("Radio group") {
                KuiRadioGroup {
                    listOf("Selected", "Unselected").forEach {
                        RadioRow(it, selected = option == it, onClick = { option = it })
                    }
                    RadioRow("Disabled", selected = false, onClick = {}, enabled = false)
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, enabled: Boolean = true, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm)) {
        KuiLabel(label, enabled = enabled)
        content()
    }
}

/** The row owns the toggle, so the label is clickable and names the checkbox. */
@Composable
private fun CheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(checked, onCheckedChange = null, enabled = enabled, interactionSource = source)
        KuiLabel(label, enabled = enabled)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSwitch(checked, onCheckedChange = null, enabled = enabled, interactionSource = source)
        KuiLabel(label, enabled = enabled)
    }
}

@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.selectable(
            selected = selected,
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiRadioButton(selected, onClick = null, enabled = enabled, interactionSource = source)
        KuiLabel(label, enabled = enabled)
    }
}
