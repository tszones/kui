package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.drawer.KuiDrawer
import dev.kui.components.drawer.KuiDrawerContent
import dev.kui.components.drawer.KuiDrawerDescription
import dev.kui.components.drawer.KuiDrawerFooter
import dev.kui.components.drawer.KuiDrawerHeader
import dev.kui.components.drawer.KuiDrawerTitle
import dev.kui.components.drawer.rememberKuiDrawerState
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Check
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Lock
import dev.kui.components.icon.Users
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.textarea.KuiTextarea

@Composable
fun DrawerExample() {
    val places = listOf("Private" to KuiIcons.Lock, "Design team" to KuiIcons.Users, "Archive" to KuiIcons.Archive)
    var place by remember { mutableStateOf("Private") }
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Move to")
    }
    KuiDrawer(open = open, onDismissRequest = { open = false }) {
        KuiDrawerHeader {
            KuiDrawerTitle("Move to")
            KuiDrawerDescription("The link to this page stays the same.")
        }
        KuiDrawerContent {
            KuiItemGroup(Modifier.selectableGroup()) {
                for ((name, icon) in places) {
                    KuiItem(
                        selected = place == name,
                        onClick = {
                            place = name
                            open = false
                        },
                        role = Role.RadioButton,
                        leading = { KuiIcon(icon, contentDescription = null) },
                        trailing = { if (place == name) KuiIcon(KuiIcons.Check, contentDescription = null) },
                    ) {
                        KuiItemTitle(name)
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerHeights() {
    var open by remember { mutableStateOf(false) }
    val state = rememberKuiDrawerState(0.5f, 0.9f)

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Members")
    }
    KuiDrawer(open = open, onDismissRequest = { open = false }, state = state) {
        KuiDrawerHeader {
            KuiDrawerTitle("Members")
        }
        KuiDrawerContent(scrollable = false) {
            LazyColumn {
                items(200) { KuiText("Member ${it + 1}", Modifier.fillMaxWidth().padding(vertical = 12.dp)) }
            }
        }
        KuiDrawerFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Done") }
        }
    }
}

@Composable
fun DrawerForm() {
    var open by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    KuiButton(onClick = { open = true }) { KuiButtonText("New task") }
    KuiDrawer(open = open, onDismissRequest = { open = false }) {
        KuiDrawerHeader {
            KuiDrawerTitle("New task")
        }
        KuiDrawerContent {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiLabel("Title")
                KuiInput(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.semantics { contentDescription = "Title" },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiLabel("Notes")
                KuiTextarea(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.semantics { contentDescription = "Notes" },
                )
            }
        }
        KuiDrawerFooter {
            KuiButton(onClick = { open = false }, enabled = title.isNotBlank()) { KuiButtonText("Add task") }
        }
    }
}
