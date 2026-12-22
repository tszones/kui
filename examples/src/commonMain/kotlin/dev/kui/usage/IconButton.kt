package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Plus
import dev.kui.components.iconbutton.KuiIconButton

@Composable
fun AddButton(onClick: () -> Unit) {
    KuiIconButton(contentDescription = "Add", onClick = onClick) {
        KuiIcon(KuiIcons.Plus, contentDescription = null)
    }
}
