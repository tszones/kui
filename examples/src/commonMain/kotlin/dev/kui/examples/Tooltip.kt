package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Copy
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Pencil
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.overlay.KuiSide
import dev.kui.components.tooltip.KuiTooltip

@Composable
fun TooltipExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        KuiTooltip("Edit") {
            KuiIconButton(onClick = {}, contentDescription = "Edit", variant = KuiIconButtonVariant.Ghost) {
                KuiIcon(KuiIcons.Pencil, contentDescription = null)
            }
        }
        KuiTooltip("Copy") {
            KuiIconButton(onClick = {}, contentDescription = "Copy", variant = KuiIconButtonVariant.Ghost) {
                KuiIcon(KuiIcons.Copy, contentDescription = null)
            }
        }
        KuiTooltip("Archive") {
            KuiIconButton(onClick = {}, contentDescription = "Archive", variant = KuiIconButtonVariant.Ghost) {
                KuiIcon(KuiIcons.Archive, contentDescription = null)
            }
        }
    }
}

@Composable
fun TooltipSides() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (side in KuiSide.entries) {
            KuiTooltip("On the ${side.name.lowercase()}", side = side) {
                KuiButton(onClick = {}, variant = KuiButtonVariant.Outline) { KuiButtonText(side.name) }
            }
        }
    }
}

@Composable
fun TooltipDisabledControl() {
    KuiTooltip("Only the owner can publish") {
        KuiButton(onClick = {}, enabled = false) { KuiButtonText("Publish") }
    }
}
