package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.sheet.KuiSheet
import dev.kui.components.sheet.KuiSheetContent
import dev.kui.components.sheet.KuiSheetFooter
import dev.kui.components.sheet.KuiSheetHeader
import dev.kui.components.sheet.KuiSheetTitle
import dev.kui.components.text.KuiText

@Composable
fun FilterSheet() {
    var open by remember { mutableStateOf(false) }

    KuiButton(onClick = { open = true }) { KuiButtonText("Filters") }
    KuiSheet(open = open, onDismissRequest = { open = false }) {
        KuiSheetHeader { KuiSheetTitle("Filters") }
        KuiSheetContent { KuiText("Your filters go here.") }
        KuiSheetFooter {
            KuiButton(onClick = { open = false }) { KuiButtonText("Apply") }
        }
    }
}
