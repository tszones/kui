package dev.kui.examples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.dialog.KuiDialog
import dev.kui.components.dialog.KuiDialogContent
import dev.kui.components.dialog.KuiDialogDescription
import dev.kui.components.dialog.KuiDialogFooter
import dev.kui.components.dialog.KuiDialogHeader
import dev.kui.components.dialog.KuiDialogTitle
import dev.kui.components.input.KuiInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.textarea.KuiTextarea

@Composable
fun DialogExample() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Share")
    }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader {
            KuiDialogTitle("Share this project")
            KuiDialogDescription("Anyone with the link can view it. Only members can make changes.")
        }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Copy link") }
        }
    }
}

@Composable
fun DialogForm() {
    var open by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("Ada Park") }
    var about by remember { mutableStateOf("") }
    var public by remember { mutableStateOf(true) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Edit profile")
    }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader {
            KuiDialogTitle("Edit profile")
            KuiDialogDescription("Other members see this next to your comments.")
        }
        KuiDialogContent {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiLabel("Name")
                KuiInput(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.semantics { contentDescription = "Name" },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiLabel("About")
                KuiTextarea(
                    value = about,
                    onValueChange = { about = it },
                    modifier = Modifier.semantics { contentDescription = "About" },
                    placeholder = "What do you work on?",
                )
            }
            PublicProfileRow(checked = public, onCheckedChange = { public = it })
        }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }, variant = KuiButtonVariant.Outline) { KuiButtonText("Cancel") }
            KuiButton(onClick = { open = false }) { KuiButtonText("Save") }
        }
    }
}

@Composable
fun DialogConfirm() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Destructive) {
        KuiButtonText("Delete project")
    }
    KuiDialog(
        open = open,
        onDismissRequest = { open = false },
        dismissOnClickOutside = false,
    ) {
        KuiDialogHeader {
            KuiDialogTitle("Delete Aurora?")
            KuiDialogDescription("The project and its 48 files are removed for everyone. This cannot be undone.")
        }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }, variant = KuiButtonVariant.Outline) { KuiButtonText("Cancel") }
            KuiButton(onClick = { open = false }, variant = KuiButtonVariant.Destructive) { KuiButtonText("Delete") }
        }
    }
}

@Composable
fun DialogLong() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Terms")
    }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader {
            KuiDialogTitle("Terms of service")
            KuiDialogDescription("Last changed on March 1.")
        }
        KuiDialogContent {
            terms.forEachIndexed { index, term -> KuiText("${index + 1}. $term") }
        }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Accept") }
        }
    }
}

private val terms = listOf(
    "You keep the rights to everything you upload. We store it and show it to the people you share it with.",
    "You can export or delete your projects at any time. Backups are removed after 30 days.",
    "Do not upload anything that you are not allowed to share.",
    "You need an account to edit a project. Keep your password to yourself, and tell us if someone else has used it.",
    "The free plan has three projects. A paid plan renews every month until you cancel it.",
    "You can cancel a paid plan at any time. It then ends with the month you have already paid for.",
    "We tell you about a new price at least 60 days before it applies to you.",
    "We may pause an account that sends spam or tries to get into the projects of others.",
    "The service is sometimes unavailable while we update it. We announce longer breaks a week before.",
    "Our support answers on working days, usually within one day.",
    "We use the data about how you use the service only to run and improve it, and do not sell it.",
    "If a term is not valid in your country, the others still apply.",
    "We write to you when these terms change. If you do not agree, you can close your account until then.",
    "The law of the country in which you live applies to these terms.",
)

/** The row owns the toggle, so the label is clickable and names the checkbox. */
@Composable
private fun PublicProfileRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(checked = checked, onCheckedChange = null, interactionSource = source)
        KuiLabel("Show my profile to everyone")
    }
}
