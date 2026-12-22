package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.collapsible.KuiCollapsible
import dev.kui.components.collapsible.kuiExpands
import dev.kui.components.icon.ChevronsUpDown
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant

@Composable
fun CollapsibleExample() {
    var open by remember { mutableStateOf(true) }

    Column(Modifier.width(360.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KuiText("Order 4189", Modifier.weight(1f), KuiTextVariant.Label)
            KuiIconButton(
                contentDescription = "Order details",
                onClick = { open = !open },
                modifier = Modifier.kuiExpands(open) { open = it },
                variant = KuiIconButtonVariant.Ghost,
            ) {
                KuiIcon(KuiIcons.ChevronsUpDown, contentDescription = null)
            }
        }
        KuiSurface(Modifier.fillMaxWidth()) {
            KuiText("Shipped on Tuesday", Modifier.padding(12.dp))
        }
        KuiCollapsible(open) {
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (line in listOf("Two wool blankets", "Pick up at Storgata 12")) {
                    KuiSurface(Modifier.fillMaxWidth()) { KuiText(line, Modifier.padding(12.dp)) }
                }
            }
        }
    }
}

@Composable
fun CollapsibleForm() {
    var open by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    Column(Modifier.width(360.dp), horizontalAlignment = Alignment.Start) {
        KuiButton(
            onClick = { open = !open },
            modifier = Modifier.kuiExpands(open) { open = it },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText(if (open) "Remove the note" else "Add a note")
        }
        KuiCollapsible(open) {
            KuiInput(
                value = note,
                onValueChange = { note = it },
                // Padding is part of what opens and closes, and leaves room for the focus ring.
                modifier = Modifier.padding(start = 4.dp, top = 12.dp, end = 4.dp, bottom = 4.dp)
                    .fillMaxWidth()
                    .semantics { contentDescription = "Note" },
                placeholder = "Leave it with the neighbors",
            )
        }
    }
}
