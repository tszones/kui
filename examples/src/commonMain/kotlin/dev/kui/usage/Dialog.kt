package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.dialog.KuiDialog
import dev.kui.components.dialog.KuiDialogContent
import dev.kui.components.dialog.KuiDialogFooter
import dev.kui.components.dialog.KuiDialogHeader
import dev.kui.components.dialog.KuiDialogTitle
import dev.kui.components.text.KuiText

@Composable
fun WelcomeDialog() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }) { KuiButtonText("What's new") }
    KuiDialog(open = open, onDismissRequest = { open = false }) {
        KuiDialogHeader { KuiDialogTitle("What's new") }
        KuiDialogContent { KuiText("Your content goes here.") }
        KuiDialogFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Close") }
        }
    }
}
