package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.data.WasteRow
import com.eyadmkv.pantryloop.domain.WASTE_LEADING_MIN
import com.eyadmkv.pantryloop.domain.WasteSummary
import com.eyadmkv.pantryloop.domain.summariseWaste
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The month line on Home (DEC-043). The count is always there; the name only when
 * one thing clearly leads, because naming a one-off or a tie reads as an accusation.
 */
class WasteSummaryTest {

    private fun row(name: String, id: String = name) = WasteRow(
        foodId = id,
        foodName = name,
        occurredAt = 0L,
    )

    @Test
    fun `a clean month is empty and says nothing`() {
        val summary = summariseWaste(emptyList())
        assertTrue(summary.isEmpty)
        assertEquals(0, summary.count)
        assertNull(summary.topFood)
    }

    @Test
    fun `count is the number of discards, not a sum of amounts`() {
        val summary = summariseWaste(listOf(row("milk"), row("bread"), row("eggs")))
        assertEquals(3, summary.count)
    }

    @Test
    fun `everything thrown out once names nothing`() {
        val summary = summariseWaste(listOf(row("milk"), row("bread"), row("eggs")))
        assertNull(summary.topFood)
    }

    @Test
    fun `one thing twice while the rest went once names that thing`() {
        val summary = summariseWaste(
            listOf(row("milk"), row("milk"), row("bread"), row("eggs")),
        )
        assertEquals(4, summary.count)
        assertEquals("milk", summary.topFood)
    }

    @Test
    fun `a tie names nothing even when both lead`() {
        val summary = summariseWaste(
            listOf(row("milk"), row("milk"), row("yoghurt"), row("yoghurt"), row("bread")),
        )
        assertEquals(5, summary.count)
        assertNull(summary.topFood)
    }

    @Test
    fun `a tie at the top names nothing, not the first one seen`() {
        val summary = summariseWaste(listOf(row("milk"), row("milk"), row("yoghurt"), row("yoghurt")))
        assertNull(summary.topFood)
    }

    @Test
    fun `a single discard names nothing and still counts`() {
        val summary = summariseWaste(listOf(row("milk")))
        assertEquals(1, summary.count)
        assertNull(summary.topFood)
    }

    @Test
    fun `the leading threshold is two discards`() {
        assertEquals(2, WASTE_LEADING_MIN)
        val one = summariseWaste(listOf(row("milk"), row("bread")))
        assertNull(one.topFood)
    }

    @Test
    fun `one thing thrown out many times leads over everything else`() {
        val rows = List(6) { row("milk") } + List(3) { row("bread") } + listOf(row("eggs"))
        val summary = summariseWaste(rows)
        assertEquals(10, summary.count)
        assertEquals("milk", summary.topFood)
    }

    @Test
    fun `the same food in different lots counts as one food`() {
        val summary = summariseWaste(
            listOf(row("milk", id = "milk-lot-a"), row("milk", id = "milk-lot-b")),
        )
        assertEquals(2, summary.count)
        assertEquals("milk", summary.topFood)
    }

    @Test
    fun `the default summary is empty`() {
        assertTrue(WasteSummary().isEmpty)
    }
}
