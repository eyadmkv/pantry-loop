package com.eyadmkv.pantryloop.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.ChronoLocalDate
import java.time.chrono.Chronology
import java.time.chrono.HijrahChronology
import java.time.chrono.IsoChronology
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * The calendar the sheet draws, worked out with no Compose in it so the maths can
 * be tested on its own. A render can show that a grid looks right; only a test can
 * show that the first of a Hijri month lands in the right column.
 *
 * Days are carried as Gregorian calendar dates whatever calendar is being shown.
 * The calendar system decides which month a day is displayed in, never which day
 * gets stored.
 */
enum class CalendarSystem(val chronology: Chronology) {
    GREGORIAN(IsoChronology.INSTANCE),
    HIJRI(HijrahChronology.INSTANCE),
}

/** One day in the grid: its number in the shown calendar, and the day itself. */
data class CalendarCell(val dayOfMonth: Int, val date: LocalDate)

/** A month as the grid draws it. Null cells are the blanks before and after it. */
data class CalendarMonth(
    val system: CalendarSystem,
    val year: Int,
    val month: Int,
    val monthLabel: String,
    val yearLabel: String,
    /** Seven labels, starting at the locale's first day of the week. */
    val weekdayLabels: List<String>,
    /** Four, five or six rows of seven cells; null is a blank. */
    val rows: List<List<CalendarCell?>>,
    val dayCount: Int,
)

object CalendarGrid {

    /**
     * The calendar a locale means by default. Saudi Arabia keeps the Hijri
     * calendar; everywhere this app runs otherwise, including Egypt, it is
     * Gregorian. Written as a rule rather than a lookup so it can be tested.
     */
    fun systemFor(locale: Locale): CalendarSystem {
        val region = locale.country.ifEmpty {
            // "ar" alone carries no region; the app's Arabic is Egypt's.
            if (locale.language == "ar") "EG" else ""
        }
        return if (locale.language == "ar" && region == "SA") CalendarSystem.HIJRI else CalendarSystem.GREGORIAN
    }

    /**
     * The locale's first day of the week.
     *
     * Week start is a fact about where someone is, not what language they read:
     * an Egyptian reading the app in English still starts the week on Saturday.
     * So the device's region decides, and the locale's own default is used only
     * when the device has no region to offer.
     */
    fun firstDayOfWeek(locale: Locale, deviceRegion: String = Locale.getDefault().country): DayOfWeek {
        val effective = when {
            locale.country.isNotEmpty() -> locale
            deviceRegion.isNotEmpty() -> Locale(locale.language, deviceRegion)
            else -> locale
        }
        return WeekFields.of(effective).firstDayOfWeek
    }

    /** Seven short weekday names in the locale, in the order the grid draws them. */
    fun weekdayLabels(locale: Locale, system: CalendarSystem = CalendarSystem.GREGORIAN): List<String> {
        val start = firstDayOfWeek(locale)
        return (0..6).map { offset ->
            val day = start.plus(offset.toLong())
            val name = day.getDisplayName(TextStyle.SHORT, locale)
            // Western digits in both languages is DEC-030; weekday names carry no digits.
            name
        }
    }

    /** The month a day falls in, in the given calendar. */
    fun monthOf(date: LocalDate, system: CalendarSystem): Triple<Int, Int, Int> {
        val chronoDate = system.chronology.date(date)
        return Triple(chronoDate.get(java.time.temporal.ChronoField.YEAR), chronoDate.get(java.time.temporal.ChronoField.MONTH_OF_YEAR), chronoDate.get(java.time.temporal.ChronoField.DAY_OF_MONTH))
    }

    /** The Gregorian day a calendar date names. */
    fun toGregorian(system: CalendarSystem, year: Int, month: Int, dayOfMonth: Int): LocalDate =
        LocalDate.from(system.chronology.date(year, month, dayOfMonth))

    /** One month forward or back in the shown calendar, never a fixed number of days. */
    fun step(system: CalendarSystem, year: Int, month: Int, months: Int): Pair<Int, Int> {
        val first = system.chronology.date(year, month, 1)
        val moved: ChronoLocalDate = first.plus(months.toLong(), ChronoUnit.MONTHS)
        return moved.get(java.time.temporal.ChronoField.YEAR) to
            moved.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
    }

    fun monthLength(system: CalendarSystem, year: Int, month: Int): Int =
        system.chronology.date(year, month, 1).lengthOfMonth()

    /**
     * The month, ready to draw: the labels, the blanks before the first day and
     * after the last, and enough rows for this month's own length.
     */
    fun month(
        locale: Locale,
        system: CalendarSystem,
        year: Int,
        month: Int,
    ): CalendarMonth {
        val first = system.chronology.date(year, month, 1)
        val length = first.lengthOfMonth()
        val start = firstDayOfWeek(locale)
        val startValue: Int = start.value
        val firstValue: Int = first.get(java.time.temporal.ChronoField.DAY_OF_WEEK)
        val leading: Int = ((firstValue - startValue) + 7) % 7
        val cells = ArrayList<CalendarCell?>(42)
        repeat(leading) { cells.add(null) }
        for (day in 1..length) {
            cells.add(CalendarCell(day, LocalDate.from(system.chronology.date(year, month, day))))
        }
        while (cells.size % 7 != 0) cells.add(null)
        val rows = cells.chunked(7)

        val monthName = first.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
            .let { java.time.Month.of(it) }
            .let { if (system == CalendarSystem.GREGORIAN) it.getDisplayName(TextStyle.FULL, locale) else hijriMonthName(it.value, locale) }
        // DEC-030: Western digits in both languages, so the year is written plainly.
        val yearNumber = year.toString()

        return CalendarMonth(
            system = system,
            year = year,
            month = month,
            monthLabel = monthName,
            yearLabel = yearNumber,
            weekdayLabels = weekdayLabels(locale, system),
            rows = rows,
            dayCount = length,
        )
    }

    /** Hijri month names, which java.time does not localise for us. */
    fun hijriMonthName(month: Int, locale: Locale): String {
        val arabic = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
        val english = listOf(
            "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula",
            "Jumada al-Akhirah", "Rajab", "Shaban", "Ramadan", "Shawwal",
            "Dhu al-Qadah", "Dhu al-Hijjah",
        )
        val index = (month - 1).coerceIn(0, 11)
        return if (locale.language == "ar") arabic[index] else english[index]
    }

    /**
     * A day written in the shown calendar: "14 Rajab 1448" or "23 December 2026".
     * Used wherever the picker's calendar is showing, so a screen never writes the
     * same day in two calendars at once.
     */
    fun label(date: LocalDate, system: CalendarSystem, locale: Locale): String {
        val (year, month, day) = monthOf(date, system)
        val monthName = if (system == CalendarSystem.GREGORIAN) {
            java.time.Month.of(month).getDisplayName(TextStyle.FULL, locale)
        } else {
            hijriMonthName(month, locale)
        }
        val yearText = if (system == CalendarSystem.HIJRI) {
            if (locale.language == "ar") "$year هـ" else "$year AH"
        } else {
            year.toString()
        }
        return "$day $monthName $yearText"
    }

    /** The day number as the app writes numbers: Western digits, per DEC-030. */
    fun dayLabel(dayOfMonth: Int): String = dayOfMonth.toString()
}
