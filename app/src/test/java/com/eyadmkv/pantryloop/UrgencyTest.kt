package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.domain.Urgency
import com.eyadmkv.pantryloop.domain.UrgencyTier
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UrgencyTest {

    private val today = LocalDate.of(2026, 12, 23)

    private fun entry(
        id: String,
        name: String,
        expiry: LocalDate? = null,
        quantity: Double? = 2.0,
        state: StockState? = null,
        mode: TrackingMode = TrackingMode.QUANTITY,
        low: Double? = null,
    ) = InventoryEntry(
        lotId = id,
        foodId = "food-$id",
        name = name,
        trackingMode = mode,
        quantity = if (mode == TrackingMode.QUANTITY) quantity else null,
        unit = if (mode == TrackingMode.QUANTITY) MeasureUnit.PIECE else null,
        stockState = state,
        lowThreshold = low,
        expiryDate = expiry,
        locationKey = "pantry",
        locationName = null,
        notes = null,
        openedAt = null,
    )

    @Test
    fun `expired comes before everything else`() {
        val entries = listOf(
            entry("a", "Rice"),
            entry("b", "Milk", expiry = today.minusDays(2)),
        )
        assertEquals(UrgencyTier.EXPIRED, Urgency.tier(entries[1], today, 3))
        assertEquals("Milk", Urgency.sorted(entries, today, 3).first().name)
    }

    @Test
    fun `expiring soon follows expired and precedes out of stock`() {
        val soon = entry("c", "Yoghurt", expiry = today.plusDays(2))
        val out = entry("d", "Eggs", quantity = 0.0)
        assertEquals(UrgencyTier.EXPIRING_SOON, Urgency.tier(soon, today, 3))
        assertEquals(UrgencyTier.OUT, Urgency.tier(out, today, 3))
        assertEquals(listOf("Yoghurt", "Eggs"), Urgency.sorted(listOf(out, soon), today, 3).map { it.name })
    }

    @Test
    fun `undated items sort last and are not treated as non expiring`() {
        val undated = entry("e", "Salt")
        val dated = entry("f", "Beans", expiry = today.plusDays(30))
        assertEquals(UrgencyTier.NO_DATE, Urgency.tier(undated, today, 3))
        assertEquals(listOf("Beans", "Salt"), Urgency.sorted(listOf(undated, dated), today, 3).map { it.name })
    }

    @Test
    fun `stock state out and low are recognised`() {
        val out = entry("g", "Bread", mode = TrackingMode.STOCK_STATE, state = StockState.OUT)
        val low = entry("h", "Apples", mode = TrackingMode.STOCK_STATE, state = StockState.LOW)
        assertEquals(UrgencyTier.OUT, Urgency.tier(out, today, 3))
        assertEquals(UrgencyTier.LOW, Urgency.tier(low, today, 3))
    }

    @Test
    fun `quantity at or below threshold is low`() {
        val low = entry("i", "Coffee", quantity = 1.0, low = 2.0)
        val fine = entry("j", "Tea", quantity = 5.0, low = 2.0)
        assertEquals(UrgencyTier.LOW, Urgency.tier(low, today, 3))
        assertEquals(UrgencyTier.NO_DATE, Urgency.tier(fine, today, 3))
    }

    @Test
    fun `same tier sorts by date then name then lot id`() {
        val a = entry("z", "Beans", expiry = today.plusDays(10))
        val b = entry("y", "Apples", expiry = today.plusDays(5))
        val sorted = Urgency.sorted(listOf(a, b), today, 3)
        assertEquals(listOf("Apples", "Beans"), sorted.map { it.name })
    }

    @Test
    fun `window is configurable`() {
        val item = entry("k", "Cheese", expiry = today.plusDays(6))
        assertEquals(UrgencyTier.LATER, Urgency.tier(item, today, 3))
        assertEquals(UrgencyTier.EXPIRING_SOON, Urgency.tier(item, today, 7))
    }
}
