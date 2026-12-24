package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.FoodSummary
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.NeedReason
import com.eyadmkv.pantryloop.domain.ShoppingGenerator
import com.eyadmkv.pantryloop.domain.TrackingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingGeneratorTest {

    private fun food(
        id: String,
        name: String,
        lots: Int,
        total: Double?,
        anyOut: Boolean = false,
        anyLow: Boolean = false,
        threshold: Double? = null,
        mode: TrackingMode = TrackingMode.QUANTITY,
    ) = FoodSummary(
        foodId = id,
        name = name,
        trackingMode = mode,
        defaultUnit = MeasureUnit.PIECE,
        lowThreshold = threshold,
        activeLotCount = lots,
        totalQuantity = total,
        anyOut = anyOut,
        anyLow = anyLow,
        soonestExpiry = null,
    )

    @Test
    fun `out of stock is suggested`() {
        val needs = ShoppingGenerator.needs(listOf(food("1", "Milk", 1, 0.0, anyOut = true)))
        assertEquals(1, needs.size)
        assertEquals(NeedReason.OUT, needs.first().reason)
    }

    @Test
    fun `a food with no lots is missing and suggested`() {
        val needs = ShoppingGenerator.needs(listOf(food("2", "Salt", 0, null)))
        assertEquals(NeedReason.MISSING, needs.first().reason)
    }

    @Test
    fun `low stock is suggested and quantity follows the threshold`() {
        val needs = ShoppingGenerator.needs(listOf(food("3", "Coffee", 1, 1.0, threshold = 3.0)))
        assertEquals(NeedReason.LOW, needs.first().reason)
        assertEquals(3.0, needs.first().quantity)
    }

    @Test
    fun `healthy stock is not suggested`() {
        val needs = ShoppingGenerator.needs(listOf(food("4", "Rice", 1, 5.0)))
        assertTrue(needs.isEmpty())
    }

    @Test
    fun `order is out then missing then low`() {
        val needs = ShoppingGenerator.needs(
            listOf(
                food("5", "Coffee", 1, 1.0, threshold = 3.0),
                food("6", "Salt", 0, null),
                food("7", "Milk", 1, 0.0, anyOut = true),
            ),
        )
        assertEquals(
            listOf(NeedReason.OUT, NeedReason.MISSING, NeedReason.LOW),
            needs.map { it.reason },
        )
    }

    @Test
    fun `stock state low is suggested`() {
        val needs = ShoppingGenerator.needs(
            listOf(food("8", "Apples", 1, null, anyLow = true, mode = TrackingMode.STOCK_STATE)),
        )
        assertEquals(NeedReason.LOW, needs.first().reason)
    }
}
