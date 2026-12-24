package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.ui.components.formatDateParts
import com.eyadmkv.pantryloop.ui.components.rowSpokenText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/**
 * The Arabic date column renders the day and the month as two separate runs, so the
 * bidi algorithm cannot reorder them. These tests pin the order of those parts, the
 * digit style, and the order a screen reader announces them in.
 */
class DateOrderTest {

    private val date = LocalDate.of(2026, 12, 14)

    @Test
    fun `arabic day comes first and month second`() {
        val (day, month) = formatDateParts(date, Locale("ar"))
        assertEquals("14", day)
        assertTrue("month should differ from the day, was $month", month != day)
        assertTrue("expected Arabic script, was $month", month.any { it.code in 0x0600..0x06FF })
    }

    @Test
    fun `digits stay western in arabic`() {
        val (day, _) = formatDateParts(date, Locale("ar"))
        assertTrue("expected ASCII digits, was $day", day.all { it in '0'..'9' })
    }

    @Test
    fun `english keeps day then month`() {
        val (day, month) = formatDateParts(date, Locale.ENGLISH)
        assertEquals("14", day)
        assertEquals("Dec", month)
    }

    @Test
    fun `the row announces name, place, quantity, status, then the date`() {
        val (day, month) = formatDateParts(date, Locale("ar"))
        val spoken = rowSpokenText(
            name = "حليب",
            place = "الثلاجة",
            quantity = "1 لتر",
            statusDetail = "منتهي",
            expiry = "$day $month",
        )
        assertEquals("حليب, الثلاجة, 1 لتر, منتهي, $day $month", spoken)
        assertTrue(spoken.indexOf(day) < spoken.indexOf(month))
        assertTrue(spoken.indexOf("حليب") < spoken.indexOf("1 لتر"))
    }
}
