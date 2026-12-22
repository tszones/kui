package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.drawer.KuiDrawer
import dev.kui.components.drawer.KuiDrawerContent
import dev.kui.components.drawer.KuiDrawerFooter
import dev.kui.components.drawer.KuiDrawerHeader
import dev.kui.components.drawer.KuiDrawerTitle
import dev.kui.components.text.KuiText

@Composable
fun DetailsDrawer() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }) { KuiButtonText("Details") }
    KuiDrawer(open = open, onDismissRequest = { open = false }) {
        KuiDrawerHeader { KuiDrawerTitle("Details") }
        KuiDrawerContent { KuiText("Your content goes here.") }
        KuiDrawerFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Done") }
        }
    }
}
