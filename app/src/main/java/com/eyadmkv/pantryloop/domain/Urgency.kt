package com.eyadmkv.pantryloop.domain

import java.time.LocalDate

/**
 * Urgency ordering for the inventory list.
 *
 * Order, most urgent first:
 *   1. Expired        - the entered date has passed
 *   2. Expiring soon  - within the configured window
 *   3. Out            - nothing left (state Out or quantity zero)
 *   4. Low            - at or below the low threshold, or state Low
 *   5. Later          - dated, but not inside the window
 *   6. No date        - nothing known, so nothing urgent
 *
 * Inside a tier the list sorts by the calendar date (soonest first, undated last),
 * then by name, then by lot id so the order is stable between recompositions.
 *
 * An item without a date is never assumed to be non-expiring; it simply carries no
 * date urgency. See EXP-01/EXP-03 and design/design-system.md.
 */
object Urgency {

    const val DEFAULT_WINDOW_DAYS = 3

    /**
     * The tier for one entry, with the window that applies to it rather than the one
     * in settings (DEC-042): a freezer's fortnight and a fridge's three days are
     * both "soon" for the thing sitting in them.
     */
    fun tier(entry: InventoryEntry, today: LocalDate, windowDays: Int): UrgencyTier {
        val window = entry.effectiveWindow(windowDays)
        return when (entry.expiryStatus(today, window)) {
            ExpiryStatus.EXPIRED -> UrgencyTier.EXPIRED
            ExpiryStatus.EXPIRING_SOON -> UrgencyTier.EXPIRING_SOON
            else -> when {
                entry.isOut -> UrgencyTier.OUT
                entry.isLow -> UrgencyTier.LOW
                entry.expiryDate != null -> UrgencyTier.LATER
                else -> UrgencyTier.NO_DATE
            }
        }
    }

    fun comparator(today: LocalDate, windowDays: Int): Comparator<InventoryEntry> =
        Comparator { a, b ->
            val tierCompare = tier(a, today, windowDays).ordinal.compareTo(tier(b, today, windowDays).ordinal)
            if (tierCompare != 0) return@Comparator tierCompare

            val dateCompare = compareDates(a.expiryDate, b.expiryDate)
            if (dateCompare != 0) return@Comparator dateCompare

            val nameCompare = a.name.compareTo(b.name, ignoreCase = true)
            if (nameCompare != 0) return@Comparator nameCompare

            a.lotId.compareTo(b.lotId)
        }

    fun sorted(entries: List<InventoryEntry>, today: LocalDate, windowDays: Int): List<InventoryEntry> =
        entries.sortedWith(comparator(today, windowDays))

    private fun compareDates(a: LocalDate?, b: LocalDate?): Int = when {
        a == null && b == null -> 0
        a == null -> 1
        b == null -> -1
        else -> a.compareTo(b)
    }
}
