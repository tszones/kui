package dev.kui.examples

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.buttongroup.KuiButtonGroup
import dev.kui.components.buttongroup.KuiButtonGroupItem
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.icon.ChevronDown
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Minus
import dev.kui.components.icon.Plus
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.overlay.kuiOpens
import dev.kui.components.text.KuiText

@Composable
fun ButtonGroupExample() {
    var page by remember { mutableStateOf(1) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText("Page $page of 10")
        KuiButtonGroup {
            KuiButtonGroupItem("Previous", { page-- }, enabled = page > 1)
            KuiButtonGroupItem("Next", { page++ }, enabled = page < 10)
        }
    }
}

@Composable
fun ButtonGroupVertical() {
    var zoom by remember { mutableStateOf(100) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText("$zoom%")
        KuiButtonGroup(orientation = Orientation.Vertical) {
            KuiButtonGroupItem("Zoom in", { zoom += 25 }, enabled = zoom < 200, showLabel = false) {
                KuiIcon(KuiIcons.Plus, null)
            }
            KuiButtonGroupItem("Zoom out", { zoom -= 25 }, enabled = zoom > 25, showLabel = false) {
                KuiIcon(KuiIcons.Minus, null)
            }
        }
    }
}

@Composable
fun ButtonGroupSplit() {
    var open by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("Draft") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText(result)
        KuiButtonGroup {
            KuiButtonGroupItem("Send", { result = "Sent" })
            KuiDropdownMenu(open, { open = it }) {
                KuiButtonGroupItem(
                    label = "More send options",
                    onClick = { open = true },
                    modifier = Modifier.kuiOpens(open) { open = it },
                    showLabel = false,
                ) { KuiIcon(KuiIcons.ChevronDown, null) }
                KuiDropdownMenuContent {
                    KuiMenuItem("Send tomorrow", onClick = { result = "Scheduled for tomorrow" })
                    KuiMenuItem("Save draft", onClick = { result = "Draft saved" })
                }
            }
        }
    }
}
