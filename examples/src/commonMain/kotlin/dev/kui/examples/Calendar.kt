package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.calendar.KuiCalendar
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.components.calendar.KuiDateRange
import dev.kui.components.calendar.KuiMultiCalendar
import dev.kui.components.calendar.KuiRangeCalendar
import dev.kui.components.calendar.KuiWeekday
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

/** An app asks the system. Here it is always the same day, so that the pictures do not change. */
private val CalendarToday = KuiDate(2026, 12, 23)

@Composable
fun CalendarExample() {
    var date by remember { mutableStateOf<KuiDate?>(KuiDate(2026, 12, 10)) }

    KuiSurface {
        KuiCalendar(date, { date = it }, CalendarToday, Modifier.padding(12.dp))
    }
}

/** Two months where there is room for them, and one on a phone. */
@Composable
fun CalendarRange() {
    var stay by remember { mutableStateOf<KuiDateRange?>(KuiDateRange(KuiDate(2026, 12, 28), KuiDate(2027, 1, 4))) }

    KuiSurface {
        Column(Modifier.padding(12.dp), Arrangement.spacedBy(12.dp)) {
            KuiRangeCalendar(
                selected = stay,
                onSelectedChange = { stay = it },
                today = CalendarToday,
                min = CalendarToday,
                isRangeEnabled = { it.length > 1 },
                months = 2,
            )
            KuiText(
                text = stay?.let { "${it.length - 1} nights" } ?: "No dates",
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.mutedForeground,
            )
        }
    }
}

@Composable
fun CalendarSeveralDays() {
    var days by remember { mutableStateOf(setOf(KuiDate(2026, 12, 7), KuiDate(2026, 12, 9), KuiDate(2026, 12, 18))) }

    KuiSurface {
        KuiMultiCalendar(days, { days = it }, CalendarToday, Modifier.padding(12.dp))
    }
}

/** Working days of the next four weeks. */
@Composable
fun CalendarDisabledDays() {
    var date by remember { mutableStateOf<KuiDate?>(null) }

    KuiSurface {
        KuiCalendar(
            selected = date,
            onSelectedChange = { date = it },
            today = CalendarToday,
            modifier = Modifier.padding(12.dp),
            min = CalendarToday,
            max = CalendarToday.plusDays(28),
            isDateEnabled = { it.weekday < KuiWeekday.Saturday },
        )
    }
}

@Composable
fun CalendarInGerman() {
    val german = remember {
        KuiDateLocale(
            months = listOf(
                "Januar", "Februar", "M\u00e4rz", "April", "Mai", "Juni",
                "Juli", "August", "September", "Oktober", "November", "Dezember",
            ),
            weekdays = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag"),
            firstDayOfWeek = KuiWeekday.Monday,
            datePattern = "EEEE, d. MMMM y",
        )
    }
    var date by remember { mutableStateOf<KuiDate?>(null) }

    KuiSurface {
        KuiCalendar(date, { date = it }, CalendarToday, Modifier.padding(12.dp), locale = german)
    }
}
