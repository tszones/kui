package dev.kui.components.calendar

import android.icu.text.DateFormatSymbols
import android.icu.text.DateFormatSymbols.ABBREVIATED
import android.icu.text.DateFormatSymbols.FORMAT
import android.icu.text.DateFormatSymbols.NARROW
import android.icu.text.DateFormatSymbols.STANDALONE
import android.icu.text.DateFormatSymbols.WIDE
import android.icu.text.DecimalFormatSymbols
import android.icu.util.Calendar
import android.icu.util.Calendar.DAY_OF_MONTH
import android.icu.util.Calendar.MONTH
import android.icu.util.Calendar.YEAR
import android.icu.util.GregorianCalendar
import android.text.format.DateFormat
import dev.kui.components.datepicker.readDates
import dev.kui.components.datepicker.readNumbers
import dev.kui.components.timepicker.KuiTime
import dev.kui.components.timepicker.format
import dev.kui.components.timepicker.readTime
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

// The page about the calendar shows these functions. Keep them the same.

fun today(): KuiDate = GregorianCalendar().run {
    KuiDate(get(YEAR), get(MONTH) + 1, get(DAY_OF_MONTH))
}

fun systemDateLocale(locale: Locale = Locale.getDefault()): KuiDateLocale {
    val names = DateFormatSymbols.getInstance(locale)
    // Android starts with an empty name, and then with Sunday.
    fun weekdays(context: Int, width: Int) =
        names.getWeekdays(context, width).let { it.drop(2) + it[1] }

    val firstDay = Calendar.getInstance(locale).firstDayOfWeek
    val digits = DecimalFormatSymbols.getInstance(locale).digits
    fun pattern(parts: String) =
        DateFormat.getBestDateTimePattern(locale, parts)

    return KuiDateLocale(
        months = names.months.toList(),
        monthTitles = names.getMonths(STANDALONE, WIDE).toList(),
        shortMonths = names.getMonths(STANDALONE, ABBREVIATED).toList(),
        weekdays = weekdays(FORMAT, WIDE),
        weekdayTitles = weekdays(STANDALONE, NARROW),
        // 1 is Sunday.
        firstDayOfWeek = KuiWeekday.entries[(firstDay + 5) % 7],
        monthPattern = pattern("yMMMM"),
        datePattern = pattern("yMMMMEEEEd"),
        inputPattern = pattern("yMd"),
        timePattern = pattern("jm"),
        amPm = names.amPmStrings.toList(),
        digits = digits.concatToString(),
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
        assertEquals("5.3.2026", german.format(date, german.inputPattern))
        assertEquals("3.2026", german.format(date.yearMonth, german.inputMonthPattern))
        assertEquals("HH:mm", german.timePattern)

        assertEquals("Thursday, March 5, 2026", systemDateLocale(Locale.US).format(date))
        assertEquals(KuiWeekday.Sunday, systemDateLocale(Locale.US).firstDayOfWeek)

        val chinese = systemDateLocale(Locale.SIMPLIFIED_CHINESE)
        assertEquals("2026\u5e743\u67085\u65e5\u661f\u671f\u56db", chinese.format(date))
        assertEquals("2026\u5e743\u6708", chinese.format(date.yearMonth))

        val egypt = systemDateLocale(Locale.forLanguageTag("ar-EG"))
        assertEquals(KuiWeekday.Saturday, egypt.firstDayOfWeek)
        assertEquals("\u0665", egypt.format(5))
    }

    @Test
    fun everyLanguageOfAndroid() {
        for (locale in Locale.getAvailableLocales()) {
            val dates = systemDateLocale(locale)
            dates.format(date)
            dates.format(date.yearMonth)
            assertEquals(date, readDates(dates.format(date, dates.inputPattern), dates.inputPattern, 1, null)?.single(), "$locale")
            assertEquals(date.yearMonth.toString(), readNumbers(dates.format(date.yearMonth, dates.inputMonthPattern), dates.inputMonthPattern, 1, null)?.single()?.let { KuiMonth(it.getValue('y'), it.getValue('M')) }.toString(), "$locale")
            for (time in listOf(KuiTime(0, 5), KuiTime(9, 30), KuiTime(12, 0), KuiTime(21, 59))) {
                assertEquals(time, readTime(dates.format(time), dates.amPm, dates.timePattern, true), "$locale, ${dates.timePattern}")
            }
        }
        today()
    }
}
