package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.icon.Bell
import dev.kui.components.icon.Bookmark
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.toggle.KuiToggle
import dev.kui.components.toggle.KuiToggleSize
import dev.kui.components.toggle.KuiToggleVariant

@Composable
fun ToggleExample() {
    var saved by remember { mutableStateOf(true) }

    KuiToggle(saved, { saved = it }, label = "Bookmark", variant = KuiToggleVariant.Outline) {
        KuiIcon(KuiIcons.Bookmark, contentDescription = null)
    }
}

@Composable
fun ToggleVariants() {
    var on by remember { mutableStateOf(setOf("Alerts")) }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (variant in KuiToggleVariant.entries) {
            KuiToggle(
                checked = "Alerts" in on,
                onCheckedChange = { on = if (it) on + "Alerts" else on - "Alerts" },
                label = "Alerts",
                variant = variant,
                showLabel = false,
            ) {
                KuiIcon(KuiIcons.Bell, contentDescription = null)
            }
            KuiToggle(
                checked = "Drafts" in on,
                onCheckedChange = { on = if (it) on + "Drafts" else on - "Drafts" },
                label = "Drafts",
                variant = variant,
            )
        }
    }
}

@Composable
fun ToggleSizes() {
    var on by remember { mutableStateOf(setOf(KuiToggleSize.Medium)) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (size in KuiToggleSize.entries) {
            KuiToggle(
                checked = size in on,
                onCheckedChange = { on = if (it) on + size else on - size },
                label = size.name,
                variant = KuiToggleVariant.Outline,
                size = size,
            )
        }
    }
}

@Composable
fun ToggleDisabled() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiToggle(checked = false, onCheckedChange = {}, label = "Off", enabled = false, variant = KuiToggleVariant.Outline)
        KuiToggle(checked = true, onCheckedChange = {}, label = "On", enabled = false, variant = KuiToggleVariant.Outline)
    }
}
