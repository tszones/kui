package dev.kui.showcase

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import dev.kui.components.textarea.KuiTextarea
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

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm)) {
        KuiLabel(label)
        content()
    }
}

/** The row owns the toggle, so the label is clickable and names the checkbox. */
@Composable
private fun CheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(checked, onCheckedChange = null, interactionSource = source)
        KuiLabel(label)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSwitch(checked, onCheckedChange = null, interactionSource = source)
        KuiLabel(label)
    }
}

@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.selectable(
            selected = selected,
            interactionSource = source,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiRadioButton(selected, onClick = null, interactionSource = source)
        KuiLabel(label)
    }
}
