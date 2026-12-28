package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.kbd.KuiKbd
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant

@Composable
fun KbdExample() {
    KuiKbd("Ctrl", "Shift", "P", contentDescription = "Control plus Shift plus P")
}

@Composable
fun KbdHint() {
    var show by remember { mutableStateOf(true) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (show) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                KuiText("Close with", variant = KuiTextVariant.Caption)
                KuiKbd("Esc", contentDescription = "Escape")
            }
        }
        KuiButton(onClick = { show = !show }, variant = KuiButtonVariant.Outline) {
            KuiButtonText(if (show) "Hide hint" else "Show hint")
        }
    }
}
