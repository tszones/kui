package dev.kui.usage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.application
import dev.kui.components.text.KuiText
import dev.kui.components.window.KuiTitleBar
import dev.kui.components.window.KuiTitleBarText
import dev.kui.components.window.KuiWindow
import dev.kui.theme.KuiTheme

fun main() = application {
    KuiTheme {
        KuiWindow(onCloseRequest = ::exitApplication, title = "Mail") {
            Column {
                KuiTitleBar { KuiTitleBarText("Mail") }
                KuiText("Your content", Modifier.padding(16.dp))
            }
        }
    }
}
