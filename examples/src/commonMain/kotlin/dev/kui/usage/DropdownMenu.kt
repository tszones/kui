package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.overlay.kuiOpens

@Composable
fun ActionsMenu() {
    var open by remember { mutableStateOf(false) }

    KuiDropdownMenu(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
        ) {
            KuiButtonText("Actions")
        }
        KuiDropdownMenuContent {
            KuiMenuItem("Rename", onClick = {})
            KuiMenuItem("Duplicate", onClick = {})
        }
    }
}
