package dev.kui.components.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.currentLocale

// The page about the calendar shows these functions. Keep them the same.

fun today(): KuiDate {
    val now = NSCalendar(NSCalendarIdentifierGregorian).components(
        NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
        fromDate = NSDate(),
    )
    return KuiDate(now.year.toInt(), now.month.toInt(), now.day.toInt())
}

@Suppress("UNCHECKED_CAST")
fun systemDateLocale(
    locale: NSLocale = NSLocale.currentLocale,
): KuiDateLocale {
    val calendar = NSCalendar(NSCalendarIdentifierGregorian)
    calendar.locale = locale
    val numbers = NSNumberFormatter().also { it.locale = locale }
    fun pattern(parts: String) =
        NSDateFormatter.dateFormatFromTemplate(parts, 0u, locale)!!
    // iOS starts with Sunday.
    fun weekdays(names: List<*>) =
        (names.drop(1) + names.first()) as List<String>

    return KuiDateLocale(
        months = calendar.monthSymbols as List<String>,
        monthTitles = calendar.standaloneMonthSymbols as List<String>,
        shortMonths = calendar.shortStandaloneMonthSymbols as List<String>,
        weekdays = weekdays(calendar.weekdaySymbols),
        weekdayTitles =
            weekdays(calendar.veryShortStandaloneWeekdaySymbols),
        // 1 is Sunday.
        firstDayOfWeek =
            KuiWeekday.entries[(calendar.firstWeekday.toInt() + 5) % 7],
        monthPattern = pattern("yMMMM"),
        datePattern = pattern("yMMMMEEEEd"),
        inputPattern = pattern("yMd"),
        timePattern = pattern("jmm"),
        amPm = listOf(calendar.AMSymbol, calendar.PMSymbol),
        digits = (0..9).joinToString("") {
            numbers.stringFromNumber(NSNumber(int = it))!!
        },
    )
}

class SystemDateLocaleTest {
    private val date = KuiDate(2026, 3, 5)

    @Test
    fun aFewLanguages() {
        val german = systemDateLocale(NSLocale("de_DE"))
        assertEquals("Donnerstag, 5. M\u00e4rz 2026", german.format(date))
        assertEquals("M\u00e4rz 2026", german.format(date.yearMonth))
        assertEquals(KuiWeekday.Monday, german.firstDayOfWeek)
        assertEquals("5.3.2026", german.format(date, german.inputPattern))
        assertEquals("3.2026", german.format(date.yearMonth, german.inputMonthPattern))
        assertEquals("HH:mm", german.timePattern)

        assertEquals("Thursday, March 5, 2026", systemDateLocale(NSLocale("en_US")).format(date))
        assertEquals(KuiWeekday.Sunday, systemDateLocale(NSLocale("en_US")).firstDayOfWeek)

        val chinese = systemDateLocale(NSLocale("zh_CN"))
        // Apple's locale data puts a space before the day of the week.
        assertEquals("2026\u5e743\u67085\u65e5 \u661f\u671f\u56db", chinese.format(date))
        assertEquals("2026\u5e743\u6708", chinese.format(date.yearMonth))

        val egypt = systemDateLocale(NSLocale("ar_EG"))
        assertEquals(KuiWeekday.Saturday, egypt.firstDayOfWeek)
        assertEquals("\u0665", egypt.format(5))
    }

    @Test
    fun theLanguageOfTheSystem() {
        val dates = systemDateLocale()
        dates.format(date)
        dates.format(today().yearMonth)
    }
}
