package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.CalendarGrid
import com.eyadmkv.pantryloop.domain.CalendarSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

/**
 * The calendar's arithmetic, tested on its own. A render can show the grid looks
 * right; only these can show that a day is in the right cell.
 */
class CalendarGridTest {

    private val english = Locale.ENGLISH
    private val arabic = Locale("ar", "EG")

    @Test
    fun theWeekStartsWhereTheDeviceIsNotWhereTheLanguageComesFrom() {
        // Arabic with an Egypt region: Saturday.
        assertEquals(DayOfWeek.SATURDAY, CalendarGrid.firstDayOfWeek(arabic, "EG"))
        // English with an Egypt region: still Saturday. The language is not the place.
        assertEquals(DayOfWeek.SATURDAY, CalendarGrid.firstDayOfWeek(Locale.ENGLISH, "EG"))
        // English with a US region: Sunday.
        assertEquals(DayOfWeek.SUNDAY, CalendarGrid.firstDayOfWeek(Locale.ENGLISH, "US"))
        // The app's own Arabic carries no region, so the device's region answers.
        assertEquals(DayOfWeek.SATURDAY, CalendarGrid.firstDayOfWeek(Locale("ar"), "EG"))
        // And with no region anywhere, the locale's own default stands.
        assertEquals(DayOfWeek.SUNDAY, CalendarGrid.firstDayOfWeek(Locale.ENGLISH, ""))
    }

    @Test
    fun weekdayLabelsStartAtTheLocalesFirstDay() {
        val labels = CalendarGrid.weekdayLabels(arabic, CalendarSystem.GREGORIAN)
        assertEquals(7, labels.size)
        assertEquals(
            DayOfWeek.SATURDAY.getDisplayName(java.time.format.TextStyle.SHORT, arabic),
            labels.first(),
        )
    }

    @Test
    fun theFirstOfTheMonthLandsInItsOwnColumn() {
        // Every month of a year, in both locales: the first day's column must be
        // exactly the gap between the locale's week start and that day's weekday.
        for (locale in listOf(english, arabic)) {
            for (month in 1..12) {
                val grid = CalendarGrid.month(locale, CalendarSystem.GREGORIAN, 2026, month)
                val first = LocalDate.of(2026, month, 1)
                val start = CalendarGrid.firstDayOfWeek(locale)
                val expected = ((first.dayOfWeek.value - start.value) + 7) % 7
                val row = grid.rows.first()
                for (index in 0 until expected) {
                    assertNull("leading blank expected at $index for $locale $month", row[index])
                }
                assertEquals(first, row[expected]?.date)
            }
        }
    }

    @Test
    fun everyCellAfterTheFirstIsTheNextDayAndBlanksCloseTheMonth() {
        val grid = CalendarGrid.month(english, CalendarSystem.GREGORIAN, 2026, 12)
        val cells = grid.rows.flatten()
        assertEquals(0, cells.size % 7)
        val days = cells.filterNotNull()
        assertEquals(grid.dayCount, days.size)
        days.forEachIndexed { index, cell ->
            assertEquals(LocalDate.of(2026, 12, index + 1), cell.date)
        }
        // Nothing but blanks after the last day.
        val afterLast = cells.dropWhile { it == null || it.dayOfMonth != grid.dayCount }.drop(1)
        assertTrue(afterLast.all { it == null })
    }

    @Test
    fun monthsTakeFourFiveOrSixRowsAsTheirOwnLengthRequires() {
        // A month that fills exactly four rows: February 2026 in English starts on
        // a Sunday and has 28 days, which is four rows of seven.
        val four = CalendarGrid.month(english, CalendarSystem.GREGORIAN, 2026, 2)
        assertEquals(28, four.dayCount)
        assertEquals(4, four.rows.size)

        // A month that needs six: 31 days with five leading blanks.
        val six = CalendarGrid.month(english, CalendarSystem.GREGORIAN, 2026, 8)
        assertEquals(31, six.dayCount)
        assertEquals(6, six.rows.size)
    }

    @Test
    fun hijriMonthsAreTwentyNineOrThirtyDays() {
        var sawTwentyNine = false
        var sawThirty = false
        for (month in 1..12) {
            val length = CalendarGrid.monthLength(CalendarSystem.HIJRI, 1447, month)
            assertTrue("hijri month $month was $length", length == 29 || length == 30)
            if (length == 29) sawTwentyNine = true
            if (length == 30) sawThirty = true
        }
        assertTrue("a year should hold both lengths", sawTwentyNine && sawThirty)
    }

    @Test
    fun everyHijriDayConvertsToItsOwnGregorianDayAndBack() {
        // The round trip, over whole Hijri years, including the 29-day months.
        for (month in 1..12) {
            val length = CalendarGrid.monthLength(CalendarSystem.HIJRI, 1447, month)
            for (day in 1..length) {
                val gregorian = CalendarGrid.toGregorian(CalendarSystem.HIJRI, 1447, month, day)
                val back = CalendarGrid.monthOf(gregorian, CalendarSystem.HIJRI)
                assertEquals("year at $month/$day", 1447, back.first)
                assertEquals("month at $month/$day", month, back.second)
                assertEquals("day at $month/$day", day, back.third)
            }
        }
    }

    @Test
    fun steppingAMonthMovesByTheCalendarsOwnMonthNotThirtyDays() {
        // December to January wraps and keeps the calendar honest.
        assertEquals(2027 to 1, CalendarGrid.step(CalendarSystem.GREGORIAN, 2026, 12, 1))
        assertEquals(2026 to 12, CalendarGrid.step(CalendarSystem.GREGORIAN, 2027, 1, -1))

        // A Hijri step is 29 or 30 Gregorian days, never a fixed 30.
        val firstOfShaban = CalendarGrid.toGregorian(CalendarSystem.HIJRI, 1447, 8, 1)
        val firstOfRamadan = CalendarGrid.toGregorian(CalendarSystem.HIJRI, 1447, 9, 1)
        val moved = java.time.temporal.ChronoUnit.DAYS.between(firstOfShaban, firstOfRamadan)
        assertTrue("a hijri month was $moved days", moved == 29L || moved == 30L)
    }

    @Test
    fun aHijriFirstOfMonthMidGregorianMonthIsInTheRightCell() {
        // Find a Hijri first of month that is not a Gregorian first: that is the
        // case a shared grid gets wrong.
        var found = false
        for (month in 1..12) {
            val gregorian = CalendarGrid.toGregorian(CalendarSystem.HIJRI, 1447, month, 1)
            if (gregorian.dayOfMonth != 1) {
                found = true
                val grid = CalendarGrid.month(english, CalendarSystem.HIJRI, 1447, month)
                val cells = grid.rows.flatten().filterNotNull()
                assertEquals(gregorian, cells.first().date)
                assertEquals(1, cells.first().dayOfMonth)
                // And it is not the first of its Gregorian month.
                assertEquals(gregorian.dayOfMonth, cells.first().date.dayOfMonth)
                assertTrue(cells.first().date.dayOfMonth != 1)
            }
        }
        assertTrue("expected at least one hijri month to start mid-gregorian-month", found)
    }

    @Test
    fun theMonthHeaderIsInTheCalendarsOwnNames() {
        val gregorian = CalendarGrid.month(english, CalendarSystem.GREGORIAN, 2026, 12)
        assertEquals("December", gregorian.monthLabel)
        assertEquals("2026", gregorian.yearLabel)

        val hijriEnglish = CalendarGrid.month(english, CalendarSystem.HIJRI, 1447, 9)
        assertEquals("Ramadan", hijriEnglish.monthLabel)
        assertEquals("1447", hijriEnglish.yearLabel)

        val hijriArabic = CalendarGrid.month(arabic, CalendarSystem.HIJRI, 1447, 9)
        assertEquals("رمضان", hijriArabic.monthLabel)
    }

    @Test
    fun numbersStayWesternInBothLanguages() {
        // DEC-030: Western digits everywhere, in both languages and both calendars.
        assertEquals("7", CalendarGrid.dayLabel(7))
        assertEquals("1447", CalendarGrid.month(arabic, CalendarSystem.HIJRI, 1447, 9).yearLabel)
        val cells = CalendarGrid.month(arabic, CalendarSystem.HIJRI, 1447, 9).rows.flatten().filterNotNull()
        assertEquals("1", CalendarGrid.dayLabel(cells.first().dayOfMonth))
    }

    @Test
    fun arabicDefaultsToGregorianAndSaudiArabiaToHijri() {
        assertEquals(CalendarSystem.GREGORIAN, CalendarGrid.systemFor(arabic))
        assertEquals(CalendarSystem.GREGORIAN, CalendarGrid.systemFor(Locale.ENGLISH))
        assertEquals(CalendarSystem.HIJRI, CalendarGrid.systemFor(Locale("ar", "SA")))
    }

    @Test
    fun theGridIsAlwaysWholeWeeks() {
        for (system in CalendarSystem.entries) {
            for (locale in listOf(english, arabic)) {
                for (month in 1..12) {
                    val grid = CalendarGrid.month(locale, system, 1447, month)
                    grid.rows.forEach { row -> assertEquals(7, row.size) }
                    assertTrue(grid.rows.size in 4..6)
                    assertNotNull(grid.monthLabel)
                }
            }
        }
    }
}
