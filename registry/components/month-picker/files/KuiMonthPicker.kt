package dev.kui.components.monthpicker

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.kui.components.calendar.Calendar
import dev.kui.components.calendar.CalendarView
import dev.kui.components.calendar.Choice
import dev.kui.components.calendar.KuiCalendarState
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.components.calendar.KuiMonth
import dev.kui.components.calendar.LocalKuiDateLocale
import dev.kui.components.calendar.cellSize
import dev.kui.components.calendar.hintOf
import dev.kui.components.datepicker.CalendarIcon
import dev.kui.components.datepicker.hasShortYear
import dev.kui.components.datepicker.latestYear
import dev.kui.components.datepicker.readNumbers
import dev.kui.components.pickerfield.KuiPickerField
import dev.kui.components.pickerfield.KuiPickerFormat
import dev.kui.theme.LocalKuiSpacing

/**
 * A text field for a month of a year, with a button that opens the months. For the date on a card,
 * or a monthly report.
 *
 * ```
 * var month by remember { mutableStateOf<KuiMonth?>(null) }
 * KuiMonthPicker(month, { month = it }, thisMonth = KuiMonth(2026, 12))
 * ```
 *
 * It works as a [dev.kui.components.datepicker.KuiDatePicker] without days: a month can be typed in
 * the order of [pattern], or as 2026-12.
 *
 * @param value the chosen month.
 * @param onValueChange called with every other month. It is `null` as long as the text is empty or no
 *   month that can be chosen. When the caller keeps the old month then, the field returns to it once
 *   the focus leaves.
 * @param thisMonth marked, and in the year that is shown first.
 * @param modifier applied to the text field.
 * @param enabled when false, the field is dimmed and cannot be focused or opened.
 * @param isError draws the border in [dev.kui.theme.KuiColors.destructive], for reasons of the caller.
 * @param errorDescription what accessibility services announce while [isError] is true.
 * @param onErrorChange called with the message when the text is no month that can be chosen, and with
 *   `null` when that is over.
 * @param min the first month that can be chosen.
 * @param max the last month that can be chosen.
 * @param isMonthEnabled whether a month can be chosen.
 * @param pattern how a month is written, for example `MM/yy` as on a card.
 * @param hint shown while the field is empty.
 * @param locale names of the months, and all words.
 */
@Composable
fun KuiMonthPicker(
    value: KuiMonth?,
    onValueChange: (KuiMonth?) -> Unit,
    thisMonth: KuiMonth,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorDescription: String = "Invalid input",
    onErrorChange: (String?) -> Unit = {},
    min: KuiMonth = KuiMonth.Min,
    max: KuiMonth = KuiMonth.Max,
    isMonthEnabled: (KuiMonth) -> Boolean = { true },
    locale: KuiDateLocale = LocalKuiDateLocale.current,
    pattern: String = locale.inputMonthPattern,
    hint: String = if (pattern == locale.inputMonthPattern) locale.inputMonthHint else hintOf(pattern),
) {
    val cell = cellSize()
    KuiPickerField(
        value = value,
        onValueChange = onValueChange,
        format = KuiPickerFormat(
            hint = hint,
            title = locale.labels.chooseMonth,
            open = locale.labels.openMonths,
            invalid = "${locale.labels.invalidMonth} $hint",
            unavailable = locale.labels.unavailableMonth,
            write = { locale.format(it, pattern) },
            read = { text, finished ->
                val latest = latestYear(thisMonth.firstDay, max.lastDay).takeIf { finished || hasShortYear(pattern) }
                readNumbers(text, pattern, 1, latest)?.single()?.let { monthOrNull(it['y'], it['M']) }
            },
            isEnabled = { it in min..max && isMonthEnabled(it) },
        ),
        modifier = modifier,
        enabled = enabled,
        isError = isError,
        errorDescription = errorDescription,
        onErrorChange = onErrorChange,
        panelWidth = cell * 7,
        icon = { CalendarIcon() },
    ) { panel ->
        val state = remember { KuiCalendarState((value ?: thisMonth).coerceIn(min, max)).apply { show(CalendarView.Months) } }
        LaunchedEffect(state) { state.requestFocus(panel.byKeyboard) }
        Calendar(state, Modifier.fillMaxWidth(), months = 1, cell, LocalKuiSpacing.current.xl) {
            Choice(
                state = state,
                chosen = value,
                min = min,
                max = max,
                enabled = true,
                cell = cell,
                locale = locale,
                goesToDays = false,
                isMonthEnabled = isMonthEnabled,
                thisMonth = thisMonth,
            ) { panel.pick(it, true) }
        }
    }
}

private fun monthOrNull(year: Int?, month: Int?): KuiMonth? = if (year in 1..9999 && month in 1..12) KuiMonth(year!!, month!!) else null
