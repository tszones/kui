package dev.kui.usage

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.kui.components.appshell.KuiAppShell
import dev.kui.components.appshell.KuiAppShellItem
import dev.kui.components.icon.Calendar
import dev.kui.components.icon.Inbox
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.text.KuiText

@Composable
fun MailShell() {
    var page by remember { mutableStateOf("inbox") }
    val icons = listOf(KuiIcons.Inbox, KuiIcons.Calendar)
    KuiAppShell(
        items = listOf("inbox", "calendar").mapIndexed { i, key ->
            KuiAppShellItem(
                key,
                key.replaceFirstChar { it.uppercase() },
                count = if (key == "inbox") "3" else null,
                onClick = { page = key },
            ) { KuiIcon(icons[i], contentDescription = null) }
        },
        selectedKey = page, title = page,
    ) { padding -> KuiText(page, Modifier.padding(padding)) }
}
