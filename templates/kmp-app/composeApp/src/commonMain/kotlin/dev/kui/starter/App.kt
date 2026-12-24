package dev.kui.starter

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.starter.ui.components.button.KuiButton
import dev.kui.starter.ui.components.button.KuiButtonText
import dev.kui.starter.ui.components.text.KuiText
import dev.kui.starter.ui.components.text.KuiTextVariant
import dev.kui.starter.ui.theme.KuiTheme
import dev.kui.starter.ui.theme.LocalKuiColors

/** The whole app, shared by the Android and the desktop entry points. */
@Composable
fun App() {
    KuiTheme {
        val colors = LocalKuiColors.current
        var clicks by remember { mutableStateOf(0) }
        Box(
            modifier = Modifier.fillMaxSize().background(colors.background).padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KuiText("Kui Starter", variant = KuiTextVariant.Heading)
                KuiText("Edit App.kt, then run the app again. The components are yours to change.")
                KuiButton(onClick = { clicks += 1 }) {
                    KuiButtonText(if (clicks == 0) "Click me" else "Clicked $clicks times")
                }
            }
        }
    }
}
