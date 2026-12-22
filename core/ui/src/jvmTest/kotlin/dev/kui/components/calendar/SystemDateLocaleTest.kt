package dev.kui.components.calendar

import dev.kui.components.datepicker.readDates
import dev.kui.components.datepicker.readNumbers
import dev.kui.components.timepicker.KuiTime
import dev.kui.components.timepicker.format
import dev.kui.components.timepicker.readTime
import java.text.DateFormatSymbols
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

// The page about the calendar shows these functions. Keep them the same.

fun today(): KuiDate =
    LocalDate.now().let { KuiDate(it.year, it.monthValue, it.dayOfMonth) }

fun systemDateLocale(locale: Locale = Locale.getDefault()): KuiDateLocale {
    fun months(style: TextStyle) =
        Month.entries.map { it.getDisplayName(style, locale) }
    fun weekdays(style: TextStyle) =
        DayOfWeek.entries.map { it.getDisplayName(style, locale) }
    fun pattern(date: FormatStyle?, time: FormatStyle?) =
        DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            date, time, IsoChronology.INSTANCE, locale,
        )
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val zero = DecimalFormatSymbols.getInstance(locale).zeroDigit

    return KuiDateLocale(
        months = months(TextStyle.FULL),
        monthTitles = months(TextStyle.FULL_STANDALONE),
        shortMonths = months(TextStyle.SHORT_STANDALONE),
        weekdays = weekdays(TextStyle.FULL),
        weekdayTitles = weekdays(TextStyle.NARROW_STANDALONE),
        firstDayOfWeek = KuiWeekday.entries[firstDay.ordinal],
        datePattern = pattern(FormatStyle.FULL, null),
        // Not the years with two digits that Java writes.
        inputPattern = pattern(FormatStyle.SHORT, null)
            .replace(Regex("y+"), "y"),
        timePattern = pattern(null, FormatStyle.SHORT),
        amPm = DateFormatSymbols.getInstance(locale).amPmStrings.toList(),
        digits = (0..9).joinToString("") { (zero + it).toString() },
    )
}

class SystemDateLocaleTest {
    private val date = KuiDate(2026, 3, 5)

    @Test
    fun aFewLanguages() {
        val german = systemDateLocale(Locale.GERMANY)
        assertEquals("Donnerstag, 5. M\u00e4rz 2026", german.format(date))
        assertEquals("M\u00e4rz 2026", german.format(date.yearMonth))
        assertEquals(KuiWeekday.Monday, german.firstDayOfWeek)
        assertEquals("05.03.2026", german.format(date, german.inputPattern))
        assertEquals("03.2026", german.format(date.yearMonth, german.inputMonthPattern))
        assertEquals("HH:mm", german.timePattern)

        assertEquals("Thursday, March 5, 2026", systemDateLocale(Locale.US).format(date))
        assertEquals(KuiWeekday.Sunday, systemDateLocale(Locale.US).firstDayOfWeek)

        val chinese = systemDateLocale(Locale.SIMPLIFIED_CHINESE)
        assertEquals("2026\u5e743\u67085\u65e5\u661f\u671f\u56db", chinese.format(date))

        val egypt = systemDateLocale(Locale.forLanguageTag("ar-EG"))
        assertEquals(KuiWeekday.Saturday, egypt.firstDayOfWeek)
        assertEquals("\u0665", egypt.format(5))
    }

    @Test
    fun everyLanguageOfJava() {
        for (locale in Locale.getAvailableLocales()) {
            val dates = systemDateLocale(locale)
            val text = dates.format(date)
            // Java writes the same, except for the era, and where a name has another form on its own (c, MMM).
            val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(FormatStyle.FULL, null, IsoChronology.INSTANCE, locale)
            if ('G' !in pattern && 'c' !in pattern && ("MMM" !in pattern || "MMMM" in pattern)) {
                val expected = java.time.format.DateTimeFormatter.ofPattern(pattern, locale)
                    .withDecimalStyle(java.time.format.DecimalStyle.of(locale)).format(LocalDate.of(2026, 3, 5))
                assertEquals(expected, text, "$locale, $pattern")
            }
            dates.format(date.yearMonth)
            assertEquals(date, readDates(dates.format(date, dates.inputPattern), dates.inputPattern, 1, null)?.single(), "$locale")
            assertEquals(date.yearMonth.toString(), readNumbers(dates.format(date.yearMonth, dates.inputMonthPattern), dates.inputMonthPattern, 1, null)?.single()?.let { KuiMonth(it.getValue('y'), it.getValue('M')) }.toString(), "$locale")
            for (time in listOf(KuiTime(0, 5), KuiTime(9, 30), KuiTime(12, 0), KuiTime(21, 59))) {
                assertEquals(time, readTime(dates.format(time), dates.amPm, dates.timePattern, true), "$locale, ${dates.timePattern}")
            }
        }
    }

    @Test
    fun theDayOfToday() {
        val before = LocalDate.now()
        val today = today()
        if (LocalDate.now() == before) assertEquals(before.toString(), today.toString())
    }
}
