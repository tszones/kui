package dev.kui.examples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.input.KuiInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.sheet.KuiSheet
import dev.kui.components.sheet.KuiSheetContent
import dev.kui.components.sheet.KuiSheetDescription
import dev.kui.components.sheet.KuiSheetFooter
import dev.kui.components.sheet.KuiSheetHeader
import dev.kui.components.sheet.KuiSheetSide
import dev.kui.components.sheet.KuiSheetTitle
import dev.kui.components.text.KuiText

@Composable
fun SheetExample() {
    var open by remember { mutableStateOf(false) }
    var owner by remember { mutableStateOf("") }
    var archived by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("Filters")
    }
    KuiSheet(open = open, onDismissRequest = { open = false }) {
        KuiSheetHeader {
            KuiSheetTitle("Filters")
            KuiSheetDescription("48 projects match.")
        }
        KuiSheetContent {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiLabel("Owner")
                KuiInput(
                    value = owner,
                    onValueChange = { owner = it },
                    modifier = Modifier.semantics { contentDescription = "Owner" },
                    placeholder = "Anyone",
                )
            }
            ArchivedRow(checked = archived, onCheckedChange = { archived = it })
        }
        KuiSheetFooter {
            KuiButton(onClick = { open = false }, variant = KuiButtonVariant.Outline) { KuiButtonText("Reset") }
            KuiButton(onClick = { open = false }) { KuiButtonText("Show projects") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SheetSides() {
    var open by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(KuiSheetSide.End) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (choice in KuiSheetSide.entries - KuiSheetSide.Auto) {
            KuiButton(
                onClick = {
                    side = choice
                    open = true
                },
                variant = KuiButtonVariant.Outline,
            ) {
                KuiButtonText(choice.name)
            }
        }
    }
    KuiSheet(open = open, onDismissRequest = { open = false }, side = side) {
        KuiSheetHeader {
            KuiSheetTitle("Release notes")
            KuiSheetDescription("Search is faster, and exports keep their comments.")
        }
        KuiSheetFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Close") }
        }
    }
}

@Composable
fun SheetList() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }, variant = KuiButtonVariant.Outline) {
        KuiButtonText("History")
    }
    KuiSheet(open = open, onDismissRequest = { open = false }) {
        KuiSheetHeader {
            KuiSheetTitle("History")
        }
        KuiSheetContent(scrollable = false) {
            LazyColumn {
                items(500) { KuiText("Version ${500 - it}", Modifier.fillMaxWidth().padding(vertical = 10.dp)) }
            }
        }
        KuiSheetFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Done") }
        }
    }
}

/** The row owns the toggle, so the label is clickable and names the checkbox. */
@Composable
private fun ArchivedRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier.toggleable(
            value = checked,
            interactionSource = source,
            indication = null,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiCheckbox(checked = checked, onCheckedChange = null, interactionSource = source)
        KuiLabel("Include archived projects")
    }
}
