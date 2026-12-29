package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.empty.KuiEmpty
import dev.kui.components.icon.Folder
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.text.KuiText

@Composable
fun EmptyExample() {
    var project by remember { mutableStateOf<String?>(null) }
    if (project == null) {
        KuiEmpty(
            title = "No projects yet",
            description = "Start a project or bring one in from a file.",
            media = { KuiIcon(KuiIcons.Folder, null, size = 32.dp) },
        ) {
            KuiButton(onClick = { project = "Untitled project" }) { KuiButtonText("Create project") }
            KuiButton(onClick = { project = "Imported project" }, variant = KuiButtonVariant.Outline) {
                KuiButtonText("Import")
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KuiText(project.orEmpty())
            KuiButton(onClick = { project = null }, variant = KuiButtonVariant.Outline) { KuiButtonText("Undo") }
        }
    }
}

@Composable
fun EmptySearch() {
    KuiEmpty(
        title = "No results for “harbor”",
        description = "Check the spelling or try fewer keywords.",
        media = { KuiIcon(KuiIcons.Search, null, size = 24.dp) },
    )
}

@Composable
fun EmptyRetry() {
    var failed by remember { mutableStateOf(true) }
    if (failed) {
        KuiEmpty("Could not load projects", description = "Check your connection and try again.") {
            KuiButton(onClick = { failed = false }) { KuiButtonText("Retry") }
        }
    } else {
        EmptyExample()
    }
}
