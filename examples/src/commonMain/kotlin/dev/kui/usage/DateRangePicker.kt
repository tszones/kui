package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateRange
import dev.kui.components.daterangepicker.KuiDateRangePicker

@Composable
fun Vacation(today: KuiDate) {
    var days by remember { mutableStateOf<KuiDateRange?>(null) }

    KuiDateRangePicker(
        value = days,
        onValueChange = { days = it },
        today = today,
        min = today,
    )
}
