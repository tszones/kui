package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.command.KuiCommand

@Composable
fun GoTo(openPage: (String) -> Unit) {
    KuiCommand {
        label("Go to")
        item("Inbox", onSelect = { openPage("inbox") }, shortcut = "Ctrl+I")
        item(
            text = "Settings",
            onSelect = { openPage("settings") },
            keywords = "preferences",
        )
    }
}
