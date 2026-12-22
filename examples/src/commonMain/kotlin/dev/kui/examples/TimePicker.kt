package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.components.datepicker.KuiDatePicker
import dev.kui.components.field.KuiField
import dev.kui.components.timepicker.KuiTime
import dev.kui.components.timepicker.KuiTimePicker

@Composable
fun TimePickerExample() {
    var time by remember { mutableStateOf<KuiTime?>(KuiTime(9, 30)) }

    KuiField("Reminder", Modifier.width(160.dp)) { field ->
        KuiTimePicker(time, { time = it }, field)
    }
}

/** Every quarter of an hour while the shop is open. */
@Composable
fun TimePickerSteps() {
    var time by remember { mutableStateOf<KuiTime?>(null) }

    KuiField("Pickup", Modifier.width(160.dp), description = "From 08:00 to 18:00.") { field ->
        KuiTimePicker(
            value = time,
            onValueChange = { time = it },
            modifier = field,
            step = 15,
            min = KuiTime(8, 0),
            max = KuiTime(18, 0),
            locale = KuiDateLocale(timePattern = "HH:mm"),
        )
    }
}

@Composable
fun TimePickerWithDate() {
    var day by remember { mutableStateOf<KuiDate?>(KuiDate(2026, 12, 24)) }
    var time by remember { mutableStateOf<KuiTime?>(KuiTime(18, 0)) }

    Row(Modifier.widthIn(max = 320.dp), Arrangement.spacedBy(8.dp)) {
        KuiField("Starts on", Modifier.weight(3f)) { field ->
            KuiDatePicker(day, { day = it }, today = KuiDate(2026, 12, 23), modifier = field)
        }
        KuiField("at", Modifier.weight(2f)) { field ->
            KuiTimePicker(time, { time = it }, field)
        }
    }
}
