package dev.kui.examples

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Copy
import dev.kui.components.icon.Folder
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Pencil
import dev.kui.components.icon.Trash
import dev.kui.components.menu.KuiMenuCheckboxItem
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.menu.KuiMenuLabel
import dev.kui.components.menu.KuiMenuRadioItem
import dev.kui.components.menu.KuiMenuSeparator
import dev.kui.components.menu.KuiMenuSub
import dev.kui.components.overlay.kuiOpens

@Composable
fun DropdownMenuExample() {
    var open by remember { mutableStateOf(false) }

    KuiDropdownMenu(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("Actions")
        }
        KuiDropdownMenuContent {
            KuiMenuItem("Rename", onClick = {}, leadingIcon = { KuiIcon(KuiIcons.Pencil, contentDescription = null) }, shortcut = "F2")
            KuiMenuItem("Duplicate", onClick = {}, leadingIcon = { KuiIcon(KuiIcons.Copy, contentDescription = null) }, shortcut = "Ctrl+D")
            KuiMenuItem("Archive", onClick = {}, enabled = false, leadingIcon = { KuiIcon(KuiIcons.Archive, contentDescription = null) })
            KuiMenuSub("Move to", leadingIcon = { KuiIcon(KuiIcons.Folder, contentDescription = null) }) {
                KuiMenuItem("Drafts", onClick = {})
                KuiMenuItem("Templates", onClick = {})
                KuiMenuItem("Shared", onClick = {})
            }
            KuiMenuSeparator()
            KuiMenuItem("Delete", onClick = {}, destructive = true, leadingIcon = { KuiIcon(KuiIcons.Trash, contentDescription = null) })
        }
    }
}

@Composable
fun DropdownMenuCheckboxes() {
    var open by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(true) }
    var rulers by remember { mutableStateOf(false) }
    var guides by remember { mutableStateOf(true) }

    KuiDropdownMenu(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("View")
        }
        KuiDropdownMenuContent {
            KuiMenuLabel("Show")
            KuiMenuCheckboxItem("Grid", grid, { grid = it }, closeOnClick = false)
            KuiMenuCheckboxItem("Rulers", rulers, { rulers = it }, closeOnClick = false)
            KuiMenuCheckboxItem("Guides", guides, { guides = it }, closeOnClick = false)
        }
    }
}

@Composable
fun DropdownMenuRadio() {
    var open by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf("Name") }

    KuiDropdownMenu(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("Sort by $order")
        }
        KuiDropdownMenuContent {
            for (option in listOf("Name", "Size", "Last changed")) {
                KuiMenuRadioItem(option, selected = order == option, onClick = { order = option })
            }
        }
    }
}
