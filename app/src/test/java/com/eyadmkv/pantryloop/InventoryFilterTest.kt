package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.InventoryFilter
import com.eyadmkv.pantryloop.domain.InventoryFiltering
import com.eyadmkv.pantryloop.domain.InventorySort
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.domain.UrgencyTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

/**
 * The filtering and ordering rules, without a screen.
 *
 * A render can show that a list looks right; it cannot show that "Expired"
 * returns exactly the expired lots. These are the numbers behind the screen.
 */
class InventoryFilterTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val window = 3
    private val locale = Locale.ENGLISH

    private fun lot(
        id: String,
        name: String,
        days: Long? = null,
        quantity: Double? = 2.0,
        mode: TrackingMode = TrackingMode.QUANTITY,
        state: StockState? = null,
        low: Double? = null,
        categoryId: String? = null,
        locationId: String? = null,
        created: Long = 0L,
    ) = InventoryEntry(
        lotId = id,
        foodId = "food-$id",
        name = name,
        trackingMode = mode,
        quantity = if (mode == TrackingMode.QUANTITY) quantity else null,
        unit = if (mode == TrackingMode.QUANTITY) MeasureUnit.PIECE else null,
        stockState = state,
        lowThreshold = low,
        expiryDate = days?.let { today.plusDays(it) },
        locationKey = null,
        locationName = null,
        locationId = locationId,
        categoryId = categoryId,
        categoryKey = null,
        categoryName = null,
        notes = null,
        openedAt = null,
        createdAt = created,
    )

    private val lots = listOf(
        lot("expired", "Yoghurt", days = -2, categoryId = "cat-dairy", locationId = "loc-fridge"),
        lot("soon", "Milk", days = 1, categoryId = "cat-dairy", locationId = "loc-fridge"),
        lot("low", "Spinach", days = 20, quantity = 1.0, low = 2.0, locationId = "loc-fridge"),
        lot("out", "Eggs", days = null, quantity = 0.0, locationId = "loc-fridge"),
        lot("later", "Rice", days = 40, categoryId = "cat-grains", locationId = "loc-pantry"),
        lot("undated", "Lentils", days = null, categoryId = "cat-grains", locationId = "loc-pantry"),
        lot(
            "stock",
            "Bread",
            days = null,
            mode = TrackingMode.STOCK_STATE,
            state = StockState.PLENTY,
            locationId = "loc-pantry",
        ),
    )

    private fun apply(filter: InventoryFilter) =
        InventoryFiltering.apply(lots, filter, today, window, locale).map { it.lotId }

    @Test
    fun statusFacetKeepsOnlyThatTier() {
        assertEquals(listOf("expired"), apply(InventoryFilter(status = UrgencyTier.EXPIRED)))
        assertEquals(listOf("soon"), apply(InventoryFilter(status = UrgencyTier.EXPIRING_SOON)))
        assertEquals(listOf("low"), apply(InventoryFilter(status = UrgencyTier.LOW)))
        assertEquals(listOf("out"), apply(InventoryFilter(status = UrgencyTier.OUT)))
    }

    @Test
    fun useSoonKeepsTheFourTiersThatNeedAttention() {
        // Everything except the dated-but-fine and the undated lots.
        assertEquals(setOf("expired", "soon", "low", "out"), apply(InventoryFilter(useSoon = true)).toSet())
    }

    @Test
    fun placeAndCategoryNarrowTogether() {
        assertEquals(
            setOf("expired", "soon", "low", "out"),
            apply(InventoryFilter(locationId = "loc-fridge")).toSet(),
        )
        assertEquals(
            listOf("expired", "soon"),
            apply(InventoryFilter(locationId = "loc-fridge", categoryId = "cat-dairy")),
        )
        // A facet that matches nothing yields nothing, rather than falling back
        // to the whole list.
        assertEquals(emptyList<String>(), apply(InventoryFilter(locationId = "loc-freezer")))
    }

    @Test
    fun trackingModeFacetSeparatesNumbersFromStockStates() {
        assertEquals(listOf("stock"), apply(InventoryFilter(trackingMode = TrackingMode.STOCK_STATE)))
        assertNull(apply(InventoryFilter(trackingMode = TrackingMode.QUANTITY)).firstOrNull { it == "stock" })
    }

    @Test
    fun facetCountCountsActiveFiltersOnly() {
        // Nothing set, and the things that are not filters at all.
        assertEquals(0, InventoryFilter().facetCount)
        assertEquals(
            0,
            InventoryFilter(useSoon = true, query = "milk", sort = InventorySort.NAME).facetCount,
        )
        // One facet, then four: an "all" row is the absence of a filter, not a filter.
        assertEquals(1, InventoryFilter(categoryId = "cat-dairy").facetCount)
        assertEquals(2, InventoryFilter(categoryId = "cat-dairy", status = UrgencyTier.LOW).facetCount)
        assertEquals(
            4,
            InventoryFilter(
                categoryId = "cat-dairy",
                locationId = "loc-fridge",
                trackingMode = TrackingMode.QUANTITY,
                status = UrgencyTier.OUT,
            ).facetCount,
        )
        assertEquals(0, InventoryFilter().clearedFacets().facetCount)
    }

    @Test
    fun clearingFacetsKeepsTheSearchAndTheSegment() {
        val filter = InventoryFilter(
            query = "mil",
            useSoon = true,
            categoryId = "cat-dairy",
            locationId = "loc-fridge",
            trackingMode = TrackingMode.QUANTITY,
            status = UrgencyTier.EXPIRING_SOON,
            sort = InventorySort.NAME,
        )
        val cleared = filter.clearedFacets()
        assertEquals(0, cleared.facetCount)
        assertEquals("mil", cleared.query)
        assertEquals(true, cleared.useSoon)
        assertEquals(InventorySort.NAME, cleared.sort)
    }

    @Test
    fun expirySortPutsUndatedLotsLast() {
        val ordered = InventoryFiltering.apply(
            lots,
            InventoryFilter(sort = InventorySort.EXPIRY),
            today,
            window,
            locale,
        ).map { it.lotId }
        // Dated lots first, soonest date leading.
        assertEquals(listOf("expired", "soon", "low", "later"), ordered.take(4))
        // Bread, Eggs and Lentils carry no date, so they come after everything dated.
        assertEquals(setOf("stock", "out", "undated"), ordered.takeLast(3).toSet())
    }

    @Test
    fun recentSortIsNewestFirst() {
        val dated = listOf(
            lot("a", "A", created = 10L),
            lot("b", "B", created = 30L),
            lot("c", "C", created = 20L),
        )
        val ordered = InventoryFiltering.apply(
            dated,
            InventoryFilter(sort = InventorySort.RECENT),
            today,
            window,
            locale,
        ).map { it.lotId }
        assertEquals(listOf("b", "c", "a"), ordered)
    }

    @Test
    fun searchNarrowsInsideTheNameAndIgnoresCase() {
        assertEquals(listOf("soon"), apply(InventoryFilter(query = "MILK")))
        assertEquals(listOf("soon"), apply(InventoryFilter(query = " milk ")))
    }
}
