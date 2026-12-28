package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.kbd.KuiKbd

@Composable
fun SearchShortcut() {
    KuiKbd("Ctrl", "K", contentDescription = "Control plus K")
}
