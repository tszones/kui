package dev.kui.examples

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.calendar.KuiMonth
import dev.kui.components.field.KuiField
import dev.kui.components.monthpicker.KuiMonthPicker

/** An app asks the system. Here it is always the same month, so that the pictures do not change. */
private val PickerMonth = KuiMonth(2026, 12)

/** A report exists for every month that is over. */
@Composable
fun MonthPickerExample() {
    var report by remember { mutableStateOf<KuiMonth?>(KuiMonth(2026, 11)) }

    KuiField("Monthly report", Modifier.width(200.dp)) { field ->
        KuiMonthPicker(
            value = report,
            onValueChange = { report = it },
            thisMonth = PickerMonth,
            modifier = field,
            min = KuiMonth(2024, 6),
            max = PickerMonth.plusMonths(-1),
        )
    }
}

@Composable
fun MonthPickerCardExpiry() {
    var expiry by remember { mutableStateOf<KuiMonth?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    KuiField("Expires", Modifier.width(200.dp), error = error) { field ->
        KuiMonthPicker(
            value = expiry,
            onValueChange = { expiry = it },
            thisMonth = PickerMonth,
            modifier = field,
            onErrorChange = { error = it },
            min = PickerMonth,
            pattern = "MM/yy",
        )
    }
}
