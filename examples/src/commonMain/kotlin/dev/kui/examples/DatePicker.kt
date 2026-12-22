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
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.components.calendar.KuiWeekday
import dev.kui.components.datepicker.KuiDatePicker
import dev.kui.components.field.KuiField

/** An app asks the system. Here it is always the same day, so that the pictures do not change. */
private val PickerToday = KuiDate(2026, 12, 23)

@Composable
fun DatePickerExample() {
    var date by remember { mutableStateOf<KuiDate?>(null) }

    KuiField("Date of birth", Modifier.width(240.dp)) { field ->
        KuiDatePicker(date, { date = it }, PickerToday, field, max = PickerToday)
    }
}

/** Working days only, and a message for everything else. */
@Composable
fun DatePickerWithMessage() {
    var date by remember { mutableStateOf<KuiDate?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    KuiField(
        label = "Delivery",
        modifier = Modifier.width(240.dp),
        description = "We deliver from Monday to Friday.",
        error = error,
    ) { field ->
        KuiDatePicker(
            value = date,
            onValueChange = { date = it },
            today = PickerToday,
            modifier = field,
            onErrorChange = { error = it },
            min = PickerToday.plusDays(1),
            isDateEnabled = { it.weekday < KuiWeekday.Saturday },
        )
    }
}

@Composable
fun DatePickerInGerman() {
    val german = remember {
        KuiDateLocale(
            months = listOf(
                "Januar", "Februar", "M\u00e4rz", "April", "Mai", "Juni",
                "Juli", "August", "September", "Oktober", "November", "Dezember",
            ),
            weekdays = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag"),
            firstDayOfWeek = KuiWeekday.Monday,
            datePattern = "EEEE, d. MMMM y",
            inputPattern = "dd.MM.y",
            inputHint = "TT.MM.JJJJ",
        )
    }
    var date by remember { mutableStateOf<KuiDate?>(PickerToday) }

    KuiField("Anreise", Modifier.width(240.dp)) { field ->
        KuiDatePicker(date, { date = it }, PickerToday, field, locale = german)
    }
}
