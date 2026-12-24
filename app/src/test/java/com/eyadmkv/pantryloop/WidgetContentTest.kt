package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.widget.WidgetContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * What the widget shows, without a widget.
 *
 * The widget is RemoteViews, which nothing can inspect; the rule that decides
 * which items appear, in what order, and how many were left out lives here.
 */
class WidgetContentTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val window = 3

    private fun lot(
        id: String,
        name: String,
        days: Long? = null,
        quantity: Double? = 2.0,
        state: StockState? = null,
        low: Double? = null,
    ) = InventoryEntry(
        lotId = id,
        foodId = "food-$id",
        name = name,
        trackingMode = TrackingMode.QUANTITY,
        quantity = quantity,
        unit = MeasureUnit.PIECE,
        stockState = state,
        lowThreshold = low,
        expiryDate = days?.let { today.plusDays(it) },
        locationKey = null,
        locationName = null,
        notes = null,
        openedAt = null,
        createdAt = 0L,
    )

    @Test
    fun onlyAttentionItemsAppear() {
        val entries = listOf(
            lot("a", "Yogurt", days = -1),
            lot("b", "Milk", days = 1),
            lot("c", "Rice", days = 40),
            lot("d", "Salt"),
        )
        val model = WidgetContent.model(entries, today, window)
        assertEquals(2, model.count)
        assertEquals(listOf("Yogurt", "Milk"), model.rows.map { it.name })
    }

    @Test
    fun theListIsOrderedMostUrgentFirst() {
        val entries = listOf(
            lot("a", "Bread", days = 2),
            lot("b", "Milk", state = StockState.OUT, quantity = 0.0),
            lot("c", "Yogurt", days = -2),
            lot("d", "Cheese", days = 1),
        )
        // The ordering rule is about the whole attention list, not the three that fit.
        val model = WidgetContent.model(entries, today, window, maxRows = 10)
        assertEquals(listOf("Yogurt", "Cheese", "Bread", "Milk"), model.rows.map { it.name })
    }

    @Test
    fun nothingNeedingAttentionIsAnEmptyModel() {
        val model = WidgetContent.model(listOf(lot("a", "Rice", days = 60)), today, window)
        assertTrue(model.isEmpty)
        assertEquals(0, model.count)
        assertTrue(model.rows.isEmpty())
        assertEquals(0, model.overflow)
    }

    @Test
    fun theEmptyStateKnowsHowMuchThereIs() {
        val entries = (1..24).map { lot("l$it", "Item $it", 30L + it) }
        val model = WidgetContent.model(entries, today, window)
        assertEquals(0, model.count)
        assertEquals(24, model.total)
    }

    @Test
    fun theOverflowIsCountedNotDropped() {
        val entries = (1..5).map { lot("l$it", "Item $it", days = -it.toLong()) }
        val model = WidgetContent.model(entries, today, window)
        assertEquals(5, model.count)
        assertEquals(WidgetContent.MAX_ROWS, model.rows.size)
        assertEquals(3, model.overflow)
    }

    @Test
    fun asManyItemsAsRowsHaveNoOverflowLine() {
        val entries = (1..WidgetContent.MAX_ROWS).map { lot("l$it", "Item $it", days = -it.toLong()) }
        val model = WidgetContent.model(entries, today, window)
        assertEquals(WidgetContent.MAX_ROWS, model.count)
        assertEquals(WidgetContent.MAX_ROWS, model.rows.size)
        assertEquals(0, model.overflow)
    }
}
