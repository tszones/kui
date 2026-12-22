package dev.kui.examples

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.breadcrumb.KuiBreadcrumb
import dev.kui.components.icon.Folder
import dev.kui.components.icon.House
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors

@Composable
fun BreadcrumbExample() {
    KuiBreadcrumb {
        page("Projects", onClick = {})
        page("Website", onClick = {})
        page("Settings")
    }
}

@Composable
fun BreadcrumbCollapsed() {
    KuiBreadcrumb(Modifier.widthIn(max = 320.dp)) {
        page("Home", onClick = {}) { KuiIcon(KuiIcons.House, contentDescription = null) }
        for (name in listOf("Documents", "Customers", "Contracts")) {
            page(name, onClick = {}) { KuiIcon(KuiIcons.Folder, contentDescription = null) }
        }
        page("Fjordkraft renewal")
    }
}

@Composable
fun BreadcrumbSeparator() {
    KuiBreadcrumb(separator = { KuiText("/", color = LocalKuiColors.current.mutedForeground) }) {
        page("core", onClick = {})
        page("ui", onClick = {})
        page("Theme.kt")
    }
}
