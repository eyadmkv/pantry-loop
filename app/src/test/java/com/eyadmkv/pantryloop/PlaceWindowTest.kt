package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.domain.Urgency
import com.eyadmkv.pantryloop.domain.UrgencyTier
import com.eyadmkv.pantryloop.domain.ExpiryStatus
import com.eyadmkv.pantryloop.domain.suggestedWindow
import com.eyadmkv.pantryloop.reminders.ExpiryReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * A place may carry its own reminder window (DEC-042).
 *
 * The rule that matters: a place with no window of its own behaves exactly as it did
 * before the column existed, and a place with one decides for the lots inside it -
 * in the list, in the sort and in the reminder. These tests hold both halves.
 */
class PlaceWindowTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    private fun lot(
        id: String,
        days: Long?,
        placeWindow: Int? = null,
        state: StockState? = null,
    ) = InventoryEntry(
        lotId = id,
        foodId = "food-$id",
        name = id,
        trackingMode = if (state != null) TrackingMode.STOCK_STATE else TrackingMode.QUANTITY,
        quantity = if (state != null) null else 1.0,
        unit = if (state != null) null else MeasureUnit.PIECE,
        stockState = state,
        lowThreshold = null,
        expiryDate = days?.let { today.plusDays(it) },
        locationKey = null,
        locationName = null,
        notes = null,
        openedAt = null,
        createdAt = 0L,
        placeWindowDays = placeWindow,
    )

    @Test
    fun aPlaceWithNoWindowInheritsTheOneInSettings() {
        val inherited = lot("milk", 4)
        assertEquals(3, inherited.effectiveWindow(3))
        assertEquals(7, inherited.effectiveWindow(7))
    }

    @Test
    fun aPlaceWithAWindowUsesItAndIgnoresSettings() {
        val frozen = lot("peas", 10, placeWindow = 14)
        assertEquals(14, frozen.effectiveWindow(3))
        assertEquals(14, frozen.effectiveWindow(30))
    }

    @Test
    fun theSameTenDaysIsSoonInAFreezerAndLaterInThePantry() {
        val frozen = lot("peas", 10, placeWindow = 14)
        val shelf = lot("rice", 10)
        assertEquals(ExpiryStatus.EXPIRING_SOON, frozen.expiryStatus(today, frozen.effectiveWindow(3)))
        assertEquals(ExpiryStatus.DATED, shelf.expiryStatus(today, shelf.effectiveWindow(3)))
        assertEquals(UrgencyTier.EXPIRING_SOON, Urgency.tier(frozen, today, 3))
        assertEquals(UrgencyTier.LATER, Urgency.tier(shelf, today, 3))
    }

    @Test
    fun theSortPutsAFreezerLotAboveAPantryLotWithTheSameDate() {
        val frozen = lot("peas", 10, placeWindow = 14)
        val shelf = lot("rice", 10)
        val sorted = Urgency.sorted(listOf(shelf, frozen), today, 3)
        assertEquals(listOf("peas", "rice"), sorted.map { it.lotId })
    }

    @Test
    fun theGlobalWindowStillDecidesWhenNoPlaceSaysOtherwise() {
        // Three days out, and the boundary is inclusive: it is soon at a window of
        // three and later at a window of two, exactly as before this change.
        val shelf = lot("rice", 3)
        assertEquals(UrgencyTier.EXPIRING_SOON, Urgency.tier(shelf, today, 3))
        assertEquals(UrgencyTier.EXPIRING_SOON, Urgency.tier(shelf, today, 5))
        assertEquals(UrgencyTier.LATER, Urgency.tier(shelf, today, 2))
    }

    @Test
    fun aSuggestedWindowExistsOnlyForTheThreePlacesWithAnOpinion() {
        assertEquals(3, suggestedWindow("fridge"))
        assertEquals(7, suggestedWindow("pantry"))
        assertEquals(14, suggestedWindow("freezer"))
        assertNull(suggestedWindow("garage-shelf"))
        assertNull(suggestedWindow(null))
    }

    @Test
    fun aReminderFiresThePlacesWindowBeforeTheDateNotTheGlobalOne() {
        val expiry = LocalDate.of(2027, 1, 20)
        val now = LocalDateTime.of(2026, 12, 25, 9, 0)
        val frozen = ExpiryReminders.fireAt(expiry, 14, now)
        val shelf = ExpiryReminders.fireAt(expiry, 3, now)
        assertEquals(LocalDate.of(2027, 1, 6), frozen.toLocalDate())
        assertEquals(LocalDate.of(2027, 1, 17), shelf.toLocalDate())
    }
}
