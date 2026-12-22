package dev.kui.showcase

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.dialog.KuiDialog
import dev.kui.components.dialog.KuiDialogContent
import dev.kui.components.dialog.KuiDialogDescription
import dev.kui.components.dialog.KuiDialogFooter
import dev.kui.components.dialog.KuiDialogHeader
import dev.kui.components.dialog.KuiDialogTitle
import dev.kui.components.text.KuiText
import dev.kui.components.toast.LocalKuiToaster
import dev.kui.theme.LocalKuiColors

@Composable
internal fun Dialogs(app: ShowcaseState) {
    fun close() {
        app.dialog = null
    }
    AboutDialog(open = app.dialog == Dialog.About, onClose = ::close)
    KuiDialog(open = app.dialog == Dialog.Shortcuts, onDismissRequest = ::close) {
        KuiDialogHeader { KuiDialogTitle("Keyboard shortcuts") }
        KuiDialogContent {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Shortcut.entries.forEach { Line(it.title, it.keys) }
            }
        }
    }
}

@Composable
private fun AboutDialog(open: Boolean, onClose: () -> Unit) {
    val browser = LocalUriHandler.current
    val toaster = LocalKuiToaster.current
    KuiDialog(open = open, onDismissRequest = onClose) {
        KuiDialogHeader {
            Image(painterResource("icon.png"), contentDescription = null, Modifier.size(48.dp))
            KuiDialogTitle("Kui Showcase")
            KuiDialogDescription("The components of Kui, for Compose Multiplatform. MIT License.")
        }
        KuiDialogContent {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                systemDetails.forEach { (name, value) -> Line(name, value) }
            }
        }
        KuiDialogFooter {
            KuiButton(
                onClick = {
                    copyToClipboard(systemDetails.joinToString("\n") { (name, value) -> "$name: $value" })
                    toaster.success("Details copied")
                },
                variant = KuiButtonVariant.Outline,
            ) { KuiButtonText("Copy details") }
            KuiButton({ browser.open(Repository) }) { KuiButtonText("GitHub") }
        }
    }
}

@Composable
private fun Line(name: String, value: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
        KuiText(name, Modifier.weight(1f))
        KuiText(value, color = LocalKuiColors.current.mutedForeground)
    }
}
