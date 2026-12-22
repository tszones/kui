package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.calendar.KuiMonth
import dev.kui.components.monthpicker.KuiMonthPicker

@Composable
fun CardExpiry(thisMonth: KuiMonth) {
    var expiry by remember { mutableStateOf<KuiMonth?>(null) }

    KuiMonthPicker(
        value = expiry,
        onValueChange = { expiry = it },
        thisMonth = thisMonth,
        min = thisMonth,
        pattern = "MM/yy",
    )
}
