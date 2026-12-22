package dev.kui.components.daterangepicker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.calendar.KuiDate
import dev.kui.components.calendar.KuiDateLocale
import dev.kui.components.calendar.KuiDateRange
import dev.kui.components.calendar.KuiRangeCalendar
import dev.kui.components.calendar.LocalKuiDateLocale
import dev.kui.components.calendar.cellSize
import dev.kui.components.calendar.rememberKuiCalendarState
import dev.kui.components.datepicker.CalendarIcon
import dev.kui.components.datepicker.hasShortYear
import dev.kui.components.datepicker.latestYear
import dev.kui.components.datepicker.readDates
import dev.kui.components.pickerfield.KuiPickerField
import dev.kui.components.pickerfield.KuiPickerFormat
import dev.kui.components.pickerfield.KuiPickerWideWindow
import dev.kui.components.pickerfield.kuiWindowWidth
import dev.kui.theme.LocalKuiSpacing

/**
 * A range to pick with one click, such as the last seven days.
 *
 * ```
 * KuiDateRangePreset("Last 7 days", KuiDateRange(today.plusDays(-6), today))
 * KuiDateRangePreset("This month", today.yearMonth.run { KuiDateRange(firstDay, lastDay) })
 * ```
 */
@Immutable
data class KuiDateRangePreset(val name: String, val range: KuiDateRange)

/**
 * A text field for the first and the last date of a range, with a button that opens a calendar.
 *
 * ```
 * var stay by remember { mutableStateOf<KuiDateRange?>(null) }
 * KuiDateRangePicker(stay, { stay = it }, today = KuiDate(2026, 12, 23))
 * ```
 *
 * Both dates can be typed one after the other, as in [dev.kui.components.datepicker.KuiDatePicker].
 * In the wrong order they change places. In the calendar the first click is one end, and the second
 * one the other end.
 *
 * @param value the chosen range. Both dates belong to it.
 * @param onValueChange called with every other range. It is `null` as long as the text is empty or
 *   no range that can be chosen. When the caller keeps the old range then, the field returns to it
 *   once the focus leaves.
 * @param today marked in the calendar.
 * @param modifier applied to the text field.
 * @param enabled when false, the field is dimmed and cannot be focused or opened.
 * @param isError draws the border in [dev.kui.theme.KuiColors.destructive], for reasons of the caller.
 * @param errorDescription what accessibility services announce while [isError] is true.
 * @param onErrorChange called with the message when the text is no range that can be chosen, and with
 *   `null` when that is over.
 * @param min the first date that can be chosen.
 * @param max the last date that can be chosen.
 * @param isDateEnabled whether a range can start or end with a date.
 * @param isRangeEnabled whether a range can be chosen, for example `{ it.length <= 31 }`.
 * @param presets ranges next to the calendar. One that breaks the rules is off.
 * @param months how many months to show side by side when the window is wide enough.
 * @param locale how dates are written, and all words.
 */
@Composable
fun KuiDateRangePicker(
    value: KuiDateRange?,
    onValueChange: (KuiDateRange?) -> Unit,
    today: KuiDate,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorDescription: String = "Invalid input",
    onErrorChange: (String?) -> Unit = {},
    min: KuiDate = KuiDate.Min,
    max: KuiDate = KuiDate.Max,
    isDateEnabled: (KuiDate) -> Boolean = { true },
    isRangeEnabled: (KuiDateRange) -> Boolean = { true },
    presets: List<KuiDateRangePreset> = emptyList(),
    months: Int = 2,
    locale: KuiDateLocale = LocalKuiDateLocale.current,
) {
    val pattern = locale.inputPattern
    val hint = "${locale.inputHint} – ${locale.inputHint}"
    val spacing = LocalKuiSpacing.current

    fun isAllowed(range: KuiDateRange) =
        range.start >= min && range.end <= max && isDateEnabled(range.start) && isDateEnabled(range.end) && isRangeEnabled(range)

    val month = cellSize() * 7
    val presetsWidth = with(LocalDensity.current) { PresetsWidth.toDp() }
    val beside = if (presets.isEmpty()) 0.dp else presetsWidth + spacing.lg
    val window = kuiWindowWidth()
    // What is left of the window after the space around the card and inside it.
    val fitting = ((window - spacing.lg * 4 - beside + spacing.xl) / (month + spacing.xl)).toInt()
    val shown = if (window < KuiPickerWideWindow) 1 else fitting.coerceIn(1, months)

    KuiPickerField(
        value = value,
        onValueChange = onValueChange,
        format = KuiPickerFormat(
            hint = hint,
            title = locale.labels.chooseDates,
            open = locale.labels.openCalendar,
            invalid = "${locale.labels.invalidDate} $hint",
            unavailable = locale.labels.unavailableDates,
            write = { "${locale.format(it.start, pattern)} – ${locale.format(it.end, pattern)}" },
            read = { text, finished ->
                readDates(text, pattern, 2, latestYear(today, max).takeIf { finished || hasShortYear(pattern) })
                    ?.let { (a, b) -> KuiDateRange(minOf(a, b), maxOf(a, b)) }
            },
            isEnabled = ::isAllowed,
        ),
        modifier = modifier,
        enabled = enabled,
        isError = isError,
        errorDescription = errorDescription,
        onErrorChange = onErrorChange,
        panelWidth = month * shown + spacing.xl * (shown - 1) + if (window < KuiPickerWideWindow) 0.dp else beside,
        icon = { CalendarIcon() },
    ) { panel ->
        val state = rememberKuiCalendarState((value?.start ?: today).yearMonth)
        LaunchedEffect(state) { state.requestFocus(panel.byKeyboard) }

        @Composable
        fun Calendar() = KuiRangeCalendar(
            selected = value,
            onSelectedChange = { panel.pick(it, true) },
            today = today,
            modifier = if (panel.isWide) Modifier else Modifier.fillMaxWidth(),
            state = state,
            min = min,
            max = max,
            isDateEnabled = isDateEnabled,
            isRangeEnabled = isRangeEnabled,
            months = shown,
            locale = locale,
        )

        @Composable
        fun Presets(modifier: Modifier) = presets.forEach { preset ->
            val isChosen = preset.range == value
            KuiButton(
                onClick = { panel.pick(preset.range, true) },
                modifier = modifier.semantics { selected = isChosen },
                variant = if (isChosen) KuiButtonVariant.Secondary else if (panel.isWide) KuiButtonVariant.Ghost else KuiButtonVariant.Outline,
                size = if (panel.isWide) KuiButtonSize.Small else KuiButtonSize.Medium,
                enabled = isAllowed(preset.range),
            ) { KuiButtonText(preset.name, if (panel.isWide) Modifier.fillMaxWidth() else Modifier) }
        }

        when {
            presets.isEmpty() -> Calendar()
            panel.isWide -> Row(horizontalArrangement = Arrangement.spacedBy(spacing.lg)) {
                Column(Modifier.width(presetsWidth), Arrangement.spacedBy(spacing.xs)) { Presets(Modifier.fillMaxWidth()) }
                Calendar()
            }
            else -> {
                PresetRow { Presets(Modifier) }
                Calendar()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetRow(content: @Composable () -> Unit) {
    val space = Arrangement.spacedBy(LocalKuiSpacing.current.sm)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = space, verticalArrangement = space) { content() }
}

/** Grows with the text. */
private val PresetsWidth = 128.sp
