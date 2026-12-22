package dev.kui.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.dialog.KuiDialog
import dev.kui.components.dialog.KuiDialogContent
import dev.kui.components.dialog.KuiDialogDescription
import dev.kui.components.dialog.KuiDialogFooter
import dev.kui.components.dialog.KuiDialogHeader
import dev.kui.components.dialog.KuiDialogTitle
import dev.kui.components.input.KuiInput
import dev.kui.components.text.KuiText
import dev.kui.components.textarea.KuiTextarea
import dev.kui.theme.LocalKuiSpacing

/**
 * A plain dialog, one with a form, a destructive confirmation, and one that is taller than the window.
 * The [Box] around each button and its dialog keeps the dialog from taking up a gap in the row.
 */
@Composable
internal fun Dialogs(onEvent: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.md)) {
        Box { ShareDialog(onEvent) }
        Box { ProfileDialog(onEvent) }
        Box { DeleteDialog(onEvent) }
        Box { TermsDialog(onEvent) }
    }
}

@Composable
private fun ShareDialog(onEvent: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) { KuiButtonText("Share") }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader {
            KuiDialogTitle("Share this project")
            KuiDialogDescription("Anyone with the link can view it. Only members can make changes.")
        }
        KuiDialogFooter {
            KuiButton(
                onClick = {
                    open = false
                    onEvent("Link copied.")
                },
            ) {
                KuiButtonText("Copy link")
            }
        }
    }
}

@Composable
private fun ProfileDialog(onEvent: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("Ada Park") }
    var about by remember { mutableStateOf("") }
    var public by remember { mutableStateOf(true) }
    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) { KuiButtonText("Edit profile") }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader {
            KuiDialogTitle("Edit profile")
            KuiDialogDescription("Other members see this next to your comments.")
        }
        KuiDialogContent {
            Field("Name") {
                KuiInput(name, { name = it }, Modifier.semantics { contentDescription = "Name" })
            }
            Field("About") {
                KuiTextarea(
                    value = about,
                    onValueChange = { about = it },
                    modifier = Modifier.semantics { contentDescription = "About" },
                    placeholder = "What do you work on?",
                )
            }
            CheckboxRow("Show my profile to everyone", public, { public = it })
        }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }, variant = KuiButtonVariant.Outline) { KuiButtonText("Cancel") }
            KuiButton(
                onClick = {
                    open = false
                    onEvent("Saved the profile of $name.")
                },
            ) {
                KuiButtonText("Save")
            }
        }
    }
}

/** A click beside it does nothing, so the project is not kept or deleted by accident. */
@Composable
private fun DeleteDialog(onEvent: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Destructive) { KuiButtonText("Delete project") }
    KuiDialog(open = open, onDismissRequest = { open = false }, dismissOnClickOutside = false) {
        KuiDialogHeader {
            KuiDialogTitle("Delete Aurora?")
            KuiDialogDescription("The project and its 48 files are removed for everyone. This cannot be undone.")
        }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }, variant = KuiButtonVariant.Outline) { KuiButtonText("Cancel") }
            KuiButton(
                onClick = {
                    open = false
                    onEvent("Deleted Aurora.")
                },
                variant = KuiButtonVariant.Destructive,
            ) {
                KuiButtonText("Delete")
            }
        }
    }
}

@Composable
private fun TermsDialog(onEvent: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) { KuiButtonText("Terms") }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader {
            KuiDialogTitle("Terms of service")
            KuiDialogDescription("Last changed on March 1.")
        }
        KuiDialogContent {
            repeat(8) { round ->
                terms.forEachIndexed { index, text -> KuiText("${round * terms.size + index + 1}. $text") }
            }
        }
        KuiDialogFooter {
            KuiButton(
                onClick = {
                    open = false
                    onEvent("Accepted the terms.")
                },
            ) {
                KuiButtonText("Accept")
            }
        }
    }
}

private val terms = listOf(
    "You keep the rights to everything you upload. We store it and show it to the people you share it with.",
    "You can export or delete your projects at any time. Backups are removed after 30 days.",
    "Do not upload anything that you are not allowed to share.",
)
