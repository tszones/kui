package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.components.togglegroup.KuiToggleGroup
import dev.kui.components.togglegroup.KuiToggleGroupItem

@Composable
fun RangePicker() {
    var range by remember { mutableStateOf("Week") }

    KuiToggleGroup(variant = KuiToggleVariant.Outline) {
        for (option in listOf("Day", "Week", "Month")) {
            KuiToggleGroupItem(
                selected = option == range,
                onClick = { range = option },
                label = option,
            )
        }
    }
}
