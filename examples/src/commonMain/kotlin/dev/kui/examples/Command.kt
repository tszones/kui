package dev.kui.examples

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.command.KuiCommand
import dev.kui.components.command.KuiCommandDialog
import dev.kui.components.icon.Folder
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.icon.Settings
import dev.kui.components.icon.Users
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun CommandExample() {
    var lastCommand by remember { mutableStateOf("Nothing yet") }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiSurface(
            modifier = Modifier.width(360.dp),
            border = BorderStroke(1.dp, LocalKuiColors.current.border),
            shape = RoundedCornerShape(LocalKuiRadius.current.lg),
        ) {
            KuiCommand(searchPlaceholder = "Type a command or search") {
                label("Suggestions")
                item("Search files", onSelect = { lastCommand = "Search files" }, leadingIcon = {
                    KuiIcon(KuiIcons.Search, contentDescription = null)
                })
                item("New folder", onSelect = { lastCommand = "New folder" }, leadingIcon = {
                    KuiIcon(KuiIcons.Folder, contentDescription = null)
                })
                separator()
                label("Settings")
                item("Members", onSelect = { lastCommand = "Members" }, keywords = "people team", shortcut = "Ctrl+M", leadingIcon = {
                    KuiIcon(KuiIcons.Users, contentDescription = null)
                })
                item("Preferences", onSelect = { lastCommand = "Preferences" }, keywords = "options", shortcut = "Ctrl+,", leadingIcon = {
                    KuiIcon(KuiIcons.Settings, contentDescription = null)
                })
            }
        }
        KuiText(lastCommand, color = LocalKuiColors.current.mutedForeground)
    }
}

@Composable
fun CommandInDialog() {
    var paletteOpen by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Online") }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiButton(onClick = { paletteOpen = true }, variant = KuiButtonVariant.Outline) {
            KuiButtonText("Change status")
        }
        KuiText(status, color = LocalKuiColors.current.mutedForeground)
        KuiCommandDialog(open = paletteOpen, onDismissRequest = { paletteOpen = false }, title = "Change status") {
            KuiCommand(searchPlaceholder = "Search a status") {
                for (name in listOf("Online", "Away", "Do not disturb", "Offline")) {
                    item(name, onSelect = {
                        status = name
                        paletteOpen = false
                    })
                }
            }
        }
    }
}
