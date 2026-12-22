package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.alertdialog.KuiAlertDialog
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.label.KuiLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AlertDialogExample() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Delete project")
    }
    KuiAlertDialog(
        open = open,
        title = "Delete Aurora?",
        description = "The project and its 48 files are removed for everyone. This cannot be undone.",
        confirmLabel = "Delete",
        onConfirm = { open = false },
        onCancel = { open = false },
        destructive = true,
    )
}

@Composable
fun AlertDialogTyped() {
    var open by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    KuiButton(
        onClick = {
            name = ""
            open = true
        },
        variant = KuiButtonVariant.Outline,
    ) {
        KuiButtonText("Delete workspace")
    }
    KuiAlertDialog(
        open = open,
        title = "Delete the workspace?",
        description = "All 12 projects in it are removed for everyone.",
        confirmLabel = "Delete workspace",
        onConfirm = { open = false },
        onCancel = { open = false },
        destructive = true,
        confirmEnabled = name == "northwind",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KuiLabel("Type northwind to confirm")
            KuiInput(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.semantics { contentDescription = "Name of the workspace" },
            )
        }
    }
}

@Composable
fun AlertDialogLoading() {
    var open by remember { mutableStateOf(false) }
    var publishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    KuiButton(
        onClick = {
            publishing = false
            open = true
        },
    ) {
        KuiButtonText("Publish")
    }
    KuiAlertDialog(
        open = open,
        title = "Publish version 2?",
        description = "It replaces version 1 for all 1,204 readers.",
        confirmLabel = "Publish",
        onConfirm = {
            publishing = true
            scope.launch {
                delay(1_500)
                open = false
            }
        },
        onCancel = { if (!publishing) open = false },
        loading = publishing,
    )
}
