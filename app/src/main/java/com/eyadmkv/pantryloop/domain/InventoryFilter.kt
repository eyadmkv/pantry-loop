package com.eyadmkv.pantryloop.domain

import java.text.Collator
import java.time.LocalDate
import java.util.Locale

/**
 * What the Inventory list is showing, in one value.
 *
 * It is one value so it can live above the screen: filters have to survive a trip
 * into an item and back (screens.md §2), and a screen that owns its own filter
 * state loses it the moment the destination is recomposed. Everything here is
 * plain data, so the filtering and ordering rules can be tested without a screen.
 */
data class InventoryFilter(
    val query: String = "",
    /** The All / Use soon segment. Not a facet: it is a view, not a narrowing. */
    val useSoon: Boolean = false,
    val categoryId: String? = null,
    val locationId: String? = null,
    val trackingMode: TrackingMode? = null,
    /** Expired, expiring soon, low or out. */
    val status: UrgencyTier? = null,
    val sort: InventorySort = InventorySort.URGENCY,
) {
    /** How many facets are narrowing the list. The segment and the search are not facets. */
    val facetCount: Int
        get() = listOfNotNull(categoryId, locationId, trackingMode, status).size

    val isNarrowed: Boolean
        get() = facetCount > 0 || useSoon || query.isNotBlank()

    /** Drop every facet and keep the search and the segment as they are. */
    fun clearedFacets(): InventoryFilter =
        copy(categoryId = null, locationId = null, trackingMode = null, status = null)

    /** Everything back to the start, for "Clear filters" on an empty result. */
    fun cleared(): InventoryFilter = InventoryFilter(sort = sort)
}

/** The four orders the list can be in (feature-specifications §6). */
enum class InventorySort { URGENCY, NAME, RECENT, EXPIRY }

object InventoryFiltering {

    /** The tiers that mean "look at this", which is what the Use soon segment shows. */
    val ATTENTION: Set<UrgencyTier> = setOf(
        UrgencyTier.EXPIRED,
        UrgencyTier.EXPIRING_SOON,
        UrgencyTier.OUT,
        UrgencyTier.LOW,
    )

    /**
     * Filter, then order. One pass, no screen involved, so the result can be
     * asserted in a unit test instead of argued about from a render.
     */
    fun apply(
        entries: List<InventoryEntry>,
        filter: InventoryFilter,
        today: LocalDate,
        windowDays: Int,
        locale: Locale,
    ): List<InventoryEntry> {
        val query = filter.query.trim()
        val kept = entries.filter { entry ->
            val tier = if (filter.status != null || filter.useSoon) {
                Urgency.tier(entry, today, windowDays)
            } else {
                null
            }
            (query.isEmpty() || matchesSearch(entry.name, query)) &&
                (filter.categoryId == null || entry.categoryId == filter.categoryId) &&
                (filter.locationId == null || entry.locationId == filter.locationId) &&
                (filter.trackingMode == null || entry.trackingMode == filter.trackingMode) &&
                (filter.status == null || tier == filter.status) &&
                (!filter.useSoon || tier in ATTENTION)
        }
        return order(kept, filter.sort, today, windowDays, locale)
    }

    private fun order(
        entries: List<InventoryEntry>,
        sort: InventorySort,
        today: LocalDate,
        windowDays: Int,
        locale: Locale,
    ): List<InventoryEntry> = when (sort) {
        InventorySort.URGENCY -> Urgency.sorted(entries, today, windowDays)
        InventorySort.NAME -> {
            val collator = Collator.getInstance(locale)
            entries.sortedWith { a, b -> collator.compare(a.name, b.name) }
        }
        InventorySort.RECENT -> entries.sortedByDescending { it.createdAt }
        InventorySort.EXPIRY -> entries.sortedWith { a, b ->
            val left = a.expiryDate
            val right = b.expiryDate
            when {
                // An item with no date is not "expiring last", it is unknown, so it
                // sorts after everything that carries a date.
                left == null && right == null -> a.name.compareTo(b.name)
                left == null -> 1
                right == null -> -1
                left != right -> left.compareTo(right)
                else -> a.name.compareTo(b.name)
            }
        }
    }
}
