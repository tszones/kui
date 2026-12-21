package dev.kui.showcase

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Kotlin UI Showcase",
        state = rememberWindowState(width = 1120.dp, height = 820.dp),
    ) {
        KuiShowcase()
    }
}
