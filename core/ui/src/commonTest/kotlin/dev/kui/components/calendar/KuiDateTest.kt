package dev.kui.components.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KuiDateTest {

    @Test
    fun everyDayFromTheYear1To9999() {
        // Counts the days one by one, with the rule for leap years written differently from the code.
        var days = KuiDate.Min.toEpochDays()
        assertEquals(-719_162, days)
        var weekday = KuiWeekday.Monday.ordinal
        for (year in 1..9999) {
            val leap = if (year % 100 == 0) year % 400 == 0 else year % 4 == 0
            val lengths = listOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
            for (month in 1..12) {
                val length = lengths[month - 1]
                if (KuiMonth(year, month).length != length) throw AssertionError("$year-$month")
                // The ends of every month, and every day of some years.
                val all = year in 1..5 || year in 1896..2104 || year > 9995
                for (day in if (all) (1..length).toList() else listOf(1, 28, length)) {
                    val date = KuiDate(year, month, day)
                    val number = days + day - 1
                    if (date.toEpochDays() != number) throw AssertionError("$date is ${date.toEpochDays()}, not $number")
                    if (KuiDate.fromEpochDays(number) != date) throw AssertionError("$number is ${KuiDate.fromEpochDays(number)}, not $date")
                    if (date.weekday.ordinal != (weekday + day - 1) % 7) throw AssertionError("$date is a ${date.weekday}")
                }
                days += length
                weekday = (weekday + length) % 7
            }
        }
        assertEquals(KuiDate.Max.toEpochDays() + 1, days)
    }

    @Test
    fun knownDays() {
        assertEquals(0, KuiDate(1970, 1, 1).toEpochDays())
        assertEquals(KuiWeekday.Thursday, KuiDate(1970, 1, 1).weekday)
        assertEquals(KuiWeekday.Saturday, KuiDate(2000, 1, 1).weekday)
        assertEquals(KuiWeekday.Wednesday, KuiDate(2026, 12, 23).weekday)
        assertEquals(KuiWeekday.Thursday, KuiDate(2024, 2, 29).weekday)
        assertEquals(2_932_896, KuiDate.Max.toEpochDays())
    }

    @Test
    fun daysThatDoNotExist() {
        for ((year, month, day) in listOf(Triple(2025, 2, 29), Triple(1900, 2, 29), Triple(2026, 4, 31), Triple(2026, 13, 1), Triple(2026, 0, 1), Triple(2026, 1, 0), Triple(0, 1, 1), Triple(10_000, 1, 1))) {
            assertNull(KuiDate.orNull(year, month, day))
            assertFailsWith<IllegalArgumentException> { KuiDate(year, month, day) }
        }
        assertEquals(KuiDate(2000, 2, 29), KuiDate.orNull(2000, 2, 29))
        assertFailsWith<IllegalArgumentException> { KuiDate.fromEpochDays(KuiDate.Max.toEpochDays() + 1) }
        assertFailsWith<IllegalArgumentException> { KuiDate.fromEpochDays(KuiDate.Min.toEpochDays() - 1) }
    }

    @Test
    fun movingByDaysAndMonths() {
        assertEquals(KuiDate(2027, 1, 1), KuiDate(2026, 12, 31).plusDays(1))
        assertEquals(KuiDate(2023, 12, 31), KuiDate(2024, 1, 1).plusDays(-1))
        assertEquals(KuiDate(2024, 2, 29), KuiDate(2024, 2, 28).plusDays(1))
        assertEquals(KuiDate(2024, 2, 29), KuiDate(2024, 1, 31).plusMonths(1))
        assertEquals(KuiDate(2025, 2, 28), KuiDate(2025, 1, 31).plusMonths(1))
        assertEquals(KuiDate(2025, 2, 28), KuiDate(2024, 2, 29).plusMonths(12))
        assertEquals(KuiDate(2025, 12, 31), KuiDate(2026, 1, 31).plusMonths(-1))
        assertEquals(KuiMonth(2025, 11), KuiMonth(2026, 1).plusMonths(-2))
    }

    @Test
    fun movingStopsAtTheEnds() {
        assertEquals(KuiDate.Max, KuiDate.Max.plusDays(1))
        assertEquals(KuiDate.Min, KuiDate.Min.plusDays(-7))
        assertEquals(KuiDate.Max, KuiDate.Max.plusDays(Int.MAX_VALUE))
        assertEquals(KuiDate(9999, 12, 5), KuiDate(9999, 11, 5).plusMonths(12))
        assertEquals(KuiMonth.Min, KuiMonth(1, 3).plusMonths(Int.MIN_VALUE))
        assertEquals(KuiMonth.Max, KuiMonth(1, 3).plusMonths(Int.MAX_VALUE))
    }

    @Test
    fun textAsInIso8601() {
        assertEquals("0001-01-01", KuiDate.Min.toString())
        assertEquals("2026-02-03", KuiDate(2026, 2, 3).toString())
        assertEquals(KuiDate(2026, 2, 3), KuiDate.parse("2026-02-03"))
        for (text in listOf("", "2026-2-3", "2026-02-30", "2026-02-03T00:00", " 2026-02-03", "0000-01-01")) assertNull(KuiDate.parse(text), text)
    }

    @Test
    fun ranges() {
        val range = KuiDateRange(KuiDate(2025, 12, 30), KuiDate(2026, 1, 2))
        assertEquals(4, range.length)
        assertTrue(KuiDate(2026, 1, 2) in range && KuiDate(2026, 1, 3) !in range)
        assertEquals(1, KuiDateRange(KuiDate.Min, KuiDate.Min).length)
        assertEquals(3_652_059, KuiDateRange(KuiDate.Min, KuiDate.Max).length)
        assertFailsWith<IllegalArgumentException> { KuiDateRange(KuiDate(2026, 1, 2), KuiDate(2026, 1, 1)) }
    }

    @Test
    fun writtenInOtherLanguages() {
        val date = KuiDate(2026, 3, 5)
        val english = KuiDateLocale()
        assertEquals("Thursday, March 5, 2026", english.format(date))
        assertEquals("March 2026", english.format(date.yearMonth))
        assertEquals("05/03/26 Mar", english.format(date, "dd/MM/yy MMM"))
        assertEquals("5 o'clock 'de' 2026", english.format(date, "d 'o''clock' '''de''' y"))
        // Chinese, as Android and iOS write it.
        val chinese = KuiDateLocale(monthPattern = "y\u5e74M\u6708", datePattern = "y\u5e74M\u6708d\u65e5EEEE", weekdays = listOf("\u661f\u671f\u4e00", "\u661f\u671f\u4e8c", "\u661f\u671f\u4e09", "\u661f\u671f\u56db", "\u661f\u671f\u4e94", "\u661f\u671f\u516d", "\u661f\u671f\u65e5"))
        assertEquals("2026\u5e743\u67085\u65e5\u661f\u671f\u56db", chinese.format(date))
        assertEquals("2026\u5e743\u6708", chinese.format(date.yearMonth))
        val russian = KuiDateLocale(months = List(12) { "марта" }, monthTitles = List(12) { "март" }, monthPattern = "LLLL y 'г'.", datePattern = "d MMMM y 'г'.")
        assertEquals("5 марта 2026 г.", russian.format(date))
        assertEquals("март 2026 г.", russian.format(date.yearMonth))
        val arabic = KuiDateLocale(digits = "٠١٢٣٤٥٦٧٨٩")
        assertEquals("٠٥/٠٣/٢٠٢٦", arabic.format(date, "dd/MM/yyyy"))
        assertEquals("٣١", arabic.format(31))
    }

    @Test
    fun mistakesInALocale() {
        assertFailsWith<IllegalArgumentException> { KuiDateLocale(months = listOf("January")) }
        assertFailsWith<IllegalArgumentException> { KuiDateLocale(weekdays = listOf("Monday")) }
        assertFailsWith<IllegalArgumentException> { KuiDateLocale(digits = "123") }
        assertFailsWith<IllegalArgumentException> { KuiDateLocale().format(KuiMonth.Min, "d MMMM") }
        assertFailsWith<IllegalArgumentException> { KuiDateLocale().format(KuiDate.Min, "hh:mm") }
    }
}
