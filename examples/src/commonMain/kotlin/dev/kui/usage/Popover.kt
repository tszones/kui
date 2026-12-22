package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.overlay.kuiOpens
import dev.kui.components.popover.KuiPopover
import dev.kui.components.popover.KuiPopoverContent
import dev.kui.components.text.KuiText

@Composable
fun HelpPopover() {
    var open by remember { mutableStateOf(false) }

    KuiPopover(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
        ) {
            KuiButtonText("Help")
        }
        KuiPopoverContent { KuiText("Your content goes here.") }
    }
}
