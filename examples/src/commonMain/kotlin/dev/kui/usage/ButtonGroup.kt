package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.buttongroup.KuiButtonGroup
import dev.kui.components.buttongroup.KuiButtonGroupItem

@Composable
fun PageActions() {
    var page by remember { mutableStateOf(1) }
    KuiButtonGroup {
        KuiButtonGroupItem("Previous", { page-- }, enabled = page > 1)
        KuiButtonGroupItem("Next", { page++ }, enabled = page < 10)
    }
}
