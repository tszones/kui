package com.tszones.kui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.*
import dev.kui.components.contextmenu.KuiContextMenu
import dev.kui.components.dialog.*
import dev.kui.components.dropdownmenu.*
import dev.kui.components.input.KuiInput
import dev.kui.components.menu.*
import dev.kui.components.overlay.kuiOpens
import dev.kui.components.popover.*
import dev.kui.components.select.KuiSelect
import dev.kui.components.tooltip.KuiTooltip
import dev.kui.theme.*

@Composable
fun Scratch(page: String, what: String, dark: Boolean) =
    KuiTheme(appearance = if (dark) KuiAppearance.Dark else KuiAppearance.Light, controlSizes = KuiControlSizes.Touch) {
        Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background).safeDrawingPadding().padding(4.dp)) {
            when (page) {
                "corners" -> {
                    for ((n, a) in listOf(
                        "TL" to Alignment.TopStart, "TR" to Alignment.TopEnd, "C" to Alignment.Center,
                        "BL" to Alignment.BottomStart, "BR" to Alignment.BottomEnd,
                    )) Box(Modifier.align(a)) { Thing(what, n) }
                }
                "list" -> LazyColumn(Modifier.fillMaxSize()) {
                    items(80) { i ->
                        Row(Modifier.fillMaxWidth().padding(4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            BasicText("Row $i"); Thing(what, "$i")
                        }
                    }
                }
                "dialog" -> {
                    var open by remember { mutableStateOf(true) }
                    KuiButton({ open = true }) { KuiButtonText("Dialog") }
                    KuiDialog(open, { open = false }) {
                        KuiDialogHeader { KuiDialogTitle("In a dialog") }
                        KuiDialogContent {
                            KuiInput("", {}, placeholder = "Name")
                            Thing(what, "D")
                        }
                    }
                }
            }
        }
    }

@Composable
private fun Thing(what: String, name: String) {
    var open by remember { mutableStateOf(false) }
    when (what) {
        "popover" -> KuiPopover(open, { open = it }) {
            KuiButton({ open = true }, Modifier.kuiOpens(open) { open = it }, variant = KuiButtonVariant.Outline) { KuiButtonText("P $name") }
            KuiPopoverContent {
                KuiPopoverHeader { KuiPopoverTitle("Image size"); KuiPopoverDescription("In pixels, for every new export.") }
                var a by remember { mutableStateOf("1200") }
                var b by remember { mutableStateOf("630") }
                KuiInput(a, { a = it }); KuiInput(b, { b = it })
            }
        }
        "menu" -> {
            var last by remember { mutableStateOf("M $name") }
            KuiDropdownMenu(open, { open = it }) {
                KuiButton({ open = true }, Modifier.kuiOpens(open) { open = it }, variant = KuiButtonVariant.Outline) { KuiButtonText(last) }
                KuiDropdownMenuContent {
                    KuiMenuLabel("File")
                    KuiMenuItem("Rename", { last = "Rename" }, shortcut = "F2")
                    KuiMenuItem("Archive", { last = "Archive" }, enabled = false)
                    KuiMenuSub("Move to") {
                        KuiMenuItem("Drafts", { last = "Drafts" }); KuiMenuItem("Templates", { last = "Templates" })
                    }
                    KuiMenuSeparator()
                    KuiMenuItem("Delete", { last = "Delete" }, destructive = true)
                }
            }
        }
        "select" -> {
            var v by remember { mutableStateOf<Int?>(if (name == "C") 500 else null) }
            KuiSelect(v, { v = it }, Modifier.width(160.dp).semantics { contentDescription = "Number $name" }, placeholder = "S $name") {
                repeat(1000) { item(it, "Number $it", enabled = it % 7 != 3) }
            }
        }
        "tooltip" -> KuiTooltip("Explains what $name does") {
            KuiButton({}, variant = KuiButtonVariant.Outline) { KuiButtonText("T $name") }
        }
        "context" -> {
            var last by remember { mutableStateOf("X $name") }
            KuiContextMenu(items = {
                KuiMenuItem("Rename", { last = "Rename" }); KuiMenuItem("Delete", { last = "Delete" }, destructive = true)
            }) {
                if (name == "C") Box(Modifier.width(240.dp)) { var t by remember { mutableStateOf("Hold these words") }; KuiInput(t, { t = it }) }
                else KuiButton({ last = "clicked" }, variant = KuiButtonVariant.Outline) { KuiButtonText(last) }
            }
        }
    }
}
