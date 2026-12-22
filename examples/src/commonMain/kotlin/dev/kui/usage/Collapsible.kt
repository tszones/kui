package dev.kui.usage

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.collapsible.KuiCollapsible
import dev.kui.components.collapsible.kuiExpands
import dev.kui.components.text.KuiText

@Composable
fun OrderDetails() {
    var open by remember { mutableStateOf(false) }

    Column {
        KuiButton(
            onClick = { open = !open },
            modifier = Modifier.kuiExpands(open) { open = it },
        ) {
            KuiButtonText("Details")
        }
        KuiCollapsible(open) { KuiText("Your content goes here.") }
    }
}
