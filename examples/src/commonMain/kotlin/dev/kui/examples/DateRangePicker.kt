package dev.kui.examples

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateRange
import dev.kui.components.daterangepicker.KuiDateRangePicker
import dev.kui.components.daterangepicker.KuiDateRangePreset
import dev.kui.components.field.KuiField

/** An app asks the system. Here it is always the same day, so that the pictures do not change. */
private val RangeToday = KuiDate(2026, 12, 23)

/** The usual ranges of a report. Nothing lies ahead, so this month ends today. */
@Composable
fun DateRangePickerExample() {
    val presets = remember {
        val month = RangeToday.yearMonth
        listOf(
            KuiDateRangePreset("Today", KuiDateRange(RangeToday, RangeToday)),
            KuiDateRangePreset("Last 7 days", KuiDateRange(RangeToday.plusDays(-6), RangeToday)),
            KuiDateRangePreset("Last 30 days", KuiDateRange(RangeToday.plusDays(-29), RangeToday)),
            KuiDateRangePreset("This month", KuiDateRange(month.firstDay, RangeToday)),
            KuiDateRangePreset("Last month", month.plusMonths(-1).run { KuiDateRange(firstDay, lastDay) }),
        )
    }
    var period by remember { mutableStateOf<KuiDateRange?>(presets[1].range) }

    KuiField("Period", Modifier.width(280.dp)) { field ->
        KuiDateRangePicker(
            value = period,
            onValueChange = { period = it },
            today = RangeToday,
            modifier = field,
            max = RangeToday,
            presets = presets,
        )
    }
}

/** A stay of two to fourteen nights that does not run into another one. */
@Composable
fun DateRangePickerStay() {
    val booked = remember { listOf(KuiDateRange(KuiDate(2027, 1, 4), KuiDate(2027, 1, 8))) }
    var stay by remember { mutableStateOf<KuiDateRange?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    KuiField(
        label = "Your stay",
        modifier = Modifier.width(280.dp),
        description = stay?.let { "${it.length - 1} nights" } ?: "2 to 14 nights",
        error = error,
    ) { field ->
        KuiDateRangePicker(
            value = stay,
            onValueChange = { stay = it },
            today = RangeToday,
            modifier = field,
            onErrorChange = { error = it },
            min = RangeToday,
            isDateEnabled = { date -> booked.none { date in it } },
            isRangeEnabled = { range ->
                range.length in 3..15 && booked.none { it.start in range }
            },
        )
    }
}
