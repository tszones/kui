package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.alertdialog.KuiAlertDialog
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText

@Composable
fun DeleteProject() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }) { KuiButtonText("Delete project") }
    KuiAlertDialog(
        open = open,
        title = "Delete this project?",
        confirmLabel = "Delete",
        onConfirm = { open = false },
        onCancel = { open = false },
        destructive = true,
    )
}
