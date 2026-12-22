package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import dev.kui.components.input.KuiInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.KuiSide
import dev.kui.components.overlay.kuiOpens
import dev.kui.components.popover.KuiPopover
import dev.kui.components.popover.KuiPopoverContent
import dev.kui.components.popover.KuiPopoverDescription
import dev.kui.components.popover.KuiPopoverHeader
import dev.kui.components.popover.KuiPopoverTitle

@Composable
fun PopoverExample() {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf("1200") }
    var height by remember { mutableStateOf("630") }

    KuiPopover(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("Size")
        }
        KuiPopoverContent {
            KuiPopoverHeader {
                KuiPopoverTitle("Image size")
                KuiPopoverDescription("In pixels, for every new export.")
            }
            SizeField("Width", width, onValueChange = { width = it })
            SizeField("Height", height, onValueChange = { height = it })
        }
    }
}

@Composable
private fun SizeField(label: String, value: String, onValueChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiLabel(label, modifier = Modifier.weight(1f))
        KuiInput(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1.5f).semantics { contentDescription = label },
        )
    }
}

@Composable
fun PopoverSides() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (side in KuiSide.entries) {
            var open by remember { mutableStateOf(false) }

            KuiPopover(open = open, onOpenChange = { open = it }) {
                KuiButton(
                    onClick = { open = true },
                    modifier = Modifier.kuiOpens(open) { open = it },
                    variant = KuiButtonVariant.Outline,
                ) {
                    KuiButtonText(side.name)
                }
                KuiPopoverContent(Modifier.width(160.dp), side = side) {
                    KuiPopoverTitle(side.name)
                }
            }
        }
    }
}

@Composable
fun PopoverAlign() {
    var open by remember { mutableStateOf(false) }

    KuiPopover(open = open, onOpenChange = { open = it }) {
        KuiButton(
            onClick = { open = true },
            modifier = Modifier.kuiOpens(open) { open = it },
            variant = KuiButtonVariant.Outline,
        ) {
            KuiButtonText("Details")
        }
        KuiPopoverContent(align = KuiAlign.Start) {
            KuiPopoverHeader {
                KuiPopoverTitle("Aurora")
                KuiPopoverDescription("48 files, last changed on March 1.")
            }
        }
    }
}
