package dev.kui.starter

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Kui Starter",
        state = rememberWindowState(size = DpSize(720.dp, 520.dp)),
    ) {
        App()
    }
}
