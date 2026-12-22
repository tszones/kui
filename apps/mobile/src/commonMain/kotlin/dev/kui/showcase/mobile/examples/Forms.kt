package dev.kui.showcase.mobile.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.input.KuiPasswordKeyboardOptions
import dev.kui.components.radiogroup.KuiRadioGroup
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.textarea.KuiTextarea
import dev.kui.showcase.mobile.CheckboxRow
import dev.kui.showcase.mobile.Field
import dev.kui.showcase.mobile.FieldAction
import dev.kui.showcase.mobile.Icon
import dev.kui.showcase.mobile.Icons
import dev.kui.showcase.mobile.RadioRow
import dev.kui.showcase.mobile.RowGroup
import dev.kui.showcase.mobile.SwitchRow
import dev.kui.showcase.mobile.named
import dev.kui.theme.LocalKuiColors

@Composable
internal fun CheckboxTerms() {
    var terms by rememberSaveable { mutableStateOf(true) }
    var news by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckboxRow("Accept terms and conditions", terms, { terms = it })
        CheckboxRow("Email me about new features", news, { news = it })
    }
}

@Composable
internal fun CheckboxTasks() {
    val tasks = listOf("Book the venue", "Send invitations", "Confirm the speakers", "Print name badges")
    val done = remember { mutableStateListOf("Book the venue", "Send invitations") }
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader {
            KuiCardTitle("Spring meetup")
            KuiCardDescription("${done.size} of ${tasks.size} done")
        }
        KuiCardContent {
            tasks.forEach { task ->
                CheckboxRow(
                    label = task,
                    checked = task in done,
                    onCheckedChange = { if (it) done.add(task) else done.remove(task) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun CheckboxStates() {
    var on by rememberSaveable { mutableStateOf(true) }
    var off by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckboxRow("Photos", on, { on = it })
        CheckboxRow("Videos", off, { off = it })
        CheckboxRow("Contacts", true, {}, enabled = false)
        CheckboxRow("Messages", false, {}, enabled = false)
    }
}

@Composable
internal fun RadioShipping() {
    var choice by rememberSaveable { mutableStateOf("Standard") }
    KuiRadioGroup(Modifier.named("Shipping")) {
        listOf("Standard", "Express", "Pick up in store").forEach { option ->
            RadioRow(option, choice == option, { choice = option })
        }
    }
}

@Composable
internal fun RadioPlans() {
    var plan by rememberSaveable { mutableStateOf("Pro") }
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader {
            KuiCardTitle("Choose a plan")
            KuiCardDescription("Billed monthly. Cancel any time.")
        }
        KuiCardContent {
            KuiRadioGroup(Modifier.named("Plan")) {
                listOf("Free" to "$0", "Pro" to "$12", "Team" to "$48").forEach { (name, price) ->
                    RadioRow(name, plan == name, { plan = name }, Modifier.fillMaxWidth()) {
                        KuiText(
                            text = price,
                            modifier = Modifier.weight(1f),
                            color = LocalKuiColors.current.mutedForeground,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
        KuiCardFooter {
            KuiButton(onClick = {}, Modifier.fillMaxWidth()) { KuiButtonText("Continue with $plan") }
        }
    }
}

@Composable
internal fun RadioStates() {
    var choice by rememberSaveable { mutableStateOf("Everyone") }
    KuiRadioGroup(Modifier.named("Who can comment")) {
        RadioRow("Everyone", choice == "Everyone", { choice = "Everyone" })
        RadioRow("Members", choice == "Members", { choice = "Members" })
        RadioRow("Nobody", selected = false, onClick = {}, enabled = false)
    }
}

@Composable
internal fun SwitchSingle() {
    var on by rememberSaveable { mutableStateOf(true) }
    SwitchRow("Airplane mode", on, { on = it }, Modifier.width(240.dp))
}

@Composable
internal fun SwitchList() {
    val names = listOf("Wi-Fi", "Bluetooth", "Mobile data", "Hotspot")
    val on = remember { mutableStateListOf("Wi-Fi", "Mobile data") }
    RowGroup(names) { name ->
        SwitchRow(name, name in on, { if (it) on.add(name) else on.remove(name) })
    }
}

@Composable
internal fun SwitchStates() {
    var on by rememberSaveable { mutableStateOf(true) }
    var off by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.width(260.dp)) {
        SwitchRow("Automatic backups", on, { on = it })
        SwitchRow("Read receipts", off, { off = it })
        SwitchRow("Managed by your company", true, {}, enabled = false)
        SwitchRow("Developer options", false, {}, enabled = false)
    }
}

@Composable
internal fun InputDefault() {
    var email by rememberSaveable { mutableStateOf("") }
    Field("Email") {
        KuiInput(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.named("Email"),
            placeholder = "you@example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        )
    }
}

@Composable
internal fun InputIcons() {
    var query by rememberSaveable { mutableStateOf("Lisbon") }
    var handle by rememberSaveable { mutableStateOf("") }
    val muted = LocalKuiColors.current.mutedForeground
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiInput(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.named("Search destinations"),
            placeholder = "Search destinations",
            leadingIcon = { Icon(Icons.Search, color = muted) },
            trailingIcon = if (query.isEmpty()) null else {
                { FieldAction("Clear", Icons.Close) { query = "" } }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        KuiInput(
            value = handle,
            onValueChange = { handle = it },
            modifier = Modifier.named("Username"),
            placeholder = "username",
            leadingIcon = { KuiText("@", color = muted) },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        )
    }
}

@Composable
internal fun InputError() {
    var email by rememberSaveable { mutableStateOf("maya@example") }
    val message = "Enter a valid email address"
    val invalid = !email.isEmailAddress()
    Field("Email", error = message.takeIf { invalid }) {
        KuiInput(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.named("Email"),
            isError = invalid,
            errorDescription = message,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        )
    }
}

internal fun String.isEmailAddress() = matches(Regex("""[^@\s]+@[^@\s]+\.[^@\s.]+"""))

@Composable
internal fun InputAddress() {
    val values = remember { mutableStateListOf("", "", "") }
    val fields = listOf("Street" to "12 Harbour Road", "City" to "Galway", "Postal code" to "H91 X2C4")
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader { KuiCardTitle("Shipping address") }
        KuiCardContent {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                fields.forEachIndexed { index, (label, placeholder) ->
                    Field(label) {
                        KuiInput(
                            value = values[index],
                            onValueChange = { values[index] = it },
                            modifier = Modifier.named(label),
                            placeholder = placeholder,
                            keyboardOptions = KeyboardOptions(
                                capitalization = if (index == 2) KeyboardCapitalization.Characters else KeyboardCapitalization.Words,
                                imeAction = if (index == fields.lastIndex) ImeAction.Done else ImeAction.Next,
                            ),
                        )
                    }
                }
            }
        }
        KuiCardFooter {
            KuiButton(onClick = {}, Modifier.fillMaxWidth(), enabled = values.all { it.isNotBlank() }) {
                KuiButtonText("Save address")
            }
        }
    }
}

@Composable
internal fun InputStates() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Field("Workspace", enabled = false) {
            KuiInput("Acme Studio", {}, Modifier.named("Workspace"), enabled = false)
        }
        Field("Invite link") {
            KuiInput("https://example.com/join/8f2k", {}, Modifier.named("Invite link"), readOnly = true)
        }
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
                    icon = if (visible) Icons.EyeOff else Icons.Eye,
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
internal fun PasswordReveal() {
    var password by remember { mutableStateOf("correct horse") }
    RevealablePassword("Password", password, { password = it })
}

@Composable
internal fun PasswordChange() {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val tooShort = new.isNotEmpty() && new.length < 8
    val different = again.isNotEmpty() && again != new
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader { KuiCardTitle("Change password") }
        KuiCardContent {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RevealablePassword("Current password", current, { current = it }, imeAction = ImeAction.Next)
                RevealablePassword(
                    label = "New password",
                    value = new,
                    onValueChange = { new = it },
                    imeAction = ImeAction.Next,
                    error = "Use at least 8 characters".takeIf { tooShort },
                )
                RevealablePassword(
                    label = "Repeat new password",
                    value = again,
                    onValueChange = { again = it },
                    error = "The passwords do not match".takeIf { different },
                )
            }
        }
        KuiCardFooter {
            KuiButton(
                onClick = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = current.isNotEmpty() && new.length >= 8 && again == new,
            ) { KuiButtonText("Update password") }
        }
    }
}

@Composable
internal fun TextareaFeedback() {
    var text by rememberSaveable { mutableStateOf("") }
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader { KuiCardTitle("Send feedback") }
        KuiCardContent {
            KuiTextarea(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.named("Feedback"),
                placeholder = "What could we do better?",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 4,
                maxLines = 8,
            )
        }
        KuiCardFooter {
            KuiButton(onClick = { text = "" }, enabled = text.isNotBlank()) { KuiButtonText("Send") }
        }
    }
}

@Composable
internal fun TextareaLimit() {
    var bio by rememberSaveable { mutableStateOf("Product designer in Lisbon. I like maps, ferries, and small type.") }
    Field("Bio") {
        KuiTextarea(
            value = bio,
            onValueChange = { bio = it },
            modifier = Modifier.named("Bio"),
            inputTransformation = InputTransformation.maxLength(160),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        KuiText(
            text = "${bio.length} / 160",
            modifier = Modifier.fillMaxWidth(),
            variant = KuiTextVariant.Caption,
            color = LocalKuiColors.current.mutedForeground,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
internal fun TextareaStates() {
    var reason by rememberSaveable { mutableStateOf("") }
    val message = "Tell us why you are closing the ticket"
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Field("Reason", error = message.takeIf { reason.isBlank() }) {
            KuiTextarea(
                value = reason,
                onValueChange = { reason = it },
                modifier = Modifier.named("Reason"),
                isError = reason.isBlank(),
                errorDescription = message,
                minLines = 2,
            )
        }
        Field("Internal notes", enabled = false) {
            KuiTextarea("Escalated on December 3.", {}, Modifier.named("Internal notes"), enabled = false, minLines = 2)
        }
    }
}
