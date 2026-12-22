package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.iconbutton.LocalKuiIconButtonContentColor

@Composable
fun IconButtonExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton(contentDescription = "Add", onClick = {}) {
            Glyph(PlusIcon)
        }
        KuiIconButton(contentDescription = "Search", onClick = {}, variant = KuiIconButtonVariant.Outline) {
            Glyph(SearchIcon)
        }
        KuiIconButton(contentDescription = "More", onClick = {}, variant = KuiIconButtonVariant.Ghost) {
            Glyph(MoreIcon)
        }
    }
}

@Composable
fun IconButtonVariants() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton("Add", onClick = {}) { Glyph(PlusIcon) }
        KuiIconButton("Copy", onClick = {}, variant = KuiIconButtonVariant.Secondary) { Glyph(CopyIcon) }
        KuiIconButton("Edit", onClick = {}, variant = KuiIconButtonVariant.Outline) { Glyph(EditIcon) }
        KuiIconButton("Notifications", onClick = {}, variant = KuiIconButtonVariant.Ghost) { Glyph(BellIcon) }
        KuiIconButton("Delete", onClick = {}, variant = KuiIconButtonVariant.Destructive) { Glyph(TrashIcon) }
    }
}

@Composable
fun IconButtonSizes() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiIconButton("Archive", onClick = {}, variant = KuiIconButtonVariant.Outline, size = KuiIconButtonSize.Small) {
            Glyph(ArchiveIcon)
        }
        KuiIconButton("Archive", onClick = {}, variant = KuiIconButtonVariant.Outline, size = KuiIconButtonSize.Medium) {
            Glyph(ArchiveIcon)
        }
        KuiIconButton("Archive", onClick = {}, variant = KuiIconButtonVariant.Outline, size = KuiIconButtonSize.Large) {
            Glyph(ArchiveIcon)
        }
    }
}

@Composable
fun IconButtonStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton("Add", onClick = {}, enabled = false) { Glyph(PlusIcon) }
        KuiIconButton("Syncing", onClick = {}, loading = true) {}
        KuiIconButton("Syncing", onClick = {}, variant = KuiIconButtonVariant.Outline, loading = true) {}
    }
}

/** Draws an icon in the color of the button around it. */
@Composable
private fun Glyph(icon: ImageVector) = Icon(icon, LocalKuiIconButtonContentColor.current)
