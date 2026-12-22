package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Bell
import dev.kui.components.icon.CircleCheck
import dev.kui.components.icon.Heart
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.icon.Settings
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun IconExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiButton(onClick = {}) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                KuiIcon(KuiIcons.Search, contentDescription = null)
                KuiButtonText("Search")
            }
        }
        KuiIconButton("Settings", onClick = {}, variant = KuiIconButtonVariant.Outline) {
            KuiIcon(KuiIcons.Settings, contentDescription = null)
        }
        KuiIcon(KuiIcons.CircleCheck, contentDescription = "Saved")
    }
}

@Composable
fun IconColors() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiButton(onClick = {}) { KuiIcon(KuiIcons.Heart, "Like") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Secondary) { KuiIcon(KuiIcons.Heart, "Like") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Destructive) { KuiIcon(KuiIcons.Heart, "Like") }
        KuiIcon(KuiIcons.Heart, "Liked", color = LocalKuiColors.current.destructive)
    }
}

@Composable
fun IconSizes() {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiIcon(KuiIcons.Bell, "Notifications")
        KuiIcon(KuiIcons.Bell, "Notifications", size = 24.dp)
        KuiIcon(KuiIcons.Bell, "Notifications", size = 48.dp)
        KuiIcon(KuiIcons.Bell, "Notifications", size = 48.dp, strokeWidth = 1f)
    }
}
