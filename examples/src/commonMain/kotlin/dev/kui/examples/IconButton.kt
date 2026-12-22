package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Bell
import dev.kui.components.icon.Copy
import dev.kui.components.icon.Ellipsis
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Pencil
import dev.kui.components.icon.Plus
import dev.kui.components.icon.Search
import dev.kui.components.icon.Trash
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant

@Composable
fun IconButtonExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton(contentDescription = "Add", onClick = {}) {
            KuiIcon(KuiIcons.Plus, contentDescription = null)
        }
        KuiIconButton(contentDescription = "Search", onClick = {}, variant = KuiIconButtonVariant.Outline) {
            KuiIcon(KuiIcons.Search, contentDescription = null)
        }
        KuiIconButton(contentDescription = "More", onClick = {}, variant = KuiIconButtonVariant.Ghost) {
            KuiIcon(KuiIcons.Ellipsis, contentDescription = null)
        }
    }
}

@Composable
fun IconButtonVariants() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton("Add", onClick = {}) { KuiIcon(KuiIcons.Plus, null) }
        KuiIconButton("Copy", onClick = {}, variant = KuiIconButtonVariant.Secondary) { KuiIcon(KuiIcons.Copy, null) }
        KuiIconButton("Edit", onClick = {}, variant = KuiIconButtonVariant.Outline) { KuiIcon(KuiIcons.Pencil, null) }
        KuiIconButton("Notifications", onClick = {}, variant = KuiIconButtonVariant.Ghost) { KuiIcon(KuiIcons.Bell, null) }
        KuiIconButton("Delete", onClick = {}, variant = KuiIconButtonVariant.Destructive) { KuiIcon(KuiIcons.Trash, null) }
    }
}

@Composable
fun IconButtonSizes() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiIconButton("Archive", onClick = {}, variant = KuiIconButtonVariant.Outline, size = KuiIconButtonSize.Small) {
            KuiIcon(KuiIcons.Archive, contentDescription = null)
        }
        KuiIconButton("Archive", onClick = {}, variant = KuiIconButtonVariant.Outline, size = KuiIconButtonSize.Medium) {
            KuiIcon(KuiIcons.Archive, contentDescription = null)
        }
        KuiIconButton("Archive", onClick = {}, variant = KuiIconButtonVariant.Outline, size = KuiIconButtonSize.Large) {
            KuiIcon(KuiIcons.Archive, contentDescription = null)
        }
    }
}

@Composable
fun IconButtonStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton("Add", onClick = {}, enabled = false) { KuiIcon(KuiIcons.Plus, contentDescription = null) }
        KuiIconButton("Syncing", onClick = {}, loading = true) {}
        KuiIconButton("Syncing", onClick = {}, variant = KuiIconButtonVariant.Outline, loading = true) {}
    }
}
