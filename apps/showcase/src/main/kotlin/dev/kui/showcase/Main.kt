package dev.kui.showcase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.kui.components.toast.KuiToaster
import dev.kui.components.window.KuiWindow
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme

fun main() = application {
    var dark by remember { mutableStateOf(false) }
    KuiTheme(appearance = if (dark) KuiAppearance.Dark else KuiAppearance.Light) {
        KuiWindow(
            onCloseRequest = ::exitApplication,
            title = "Kui Showcase",
            state = rememberWindowState(width = 1120.dp, height = 820.dp),
        ) {
            KuiToaster {
                KuiShowcase(dark, onDarkChange = { dark = it })
            }
        }
    }
}
