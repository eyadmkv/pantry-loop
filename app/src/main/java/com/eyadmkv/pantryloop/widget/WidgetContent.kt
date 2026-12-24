package com.eyadmkv.pantryloop.widget

import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.InventoryFiltering
import com.eyadmkv.pantryloop.domain.Urgency
import java.time.LocalDate

/**
 * What the home-screen widget shows, as plain data.
 *
 * The widget itself is RemoteViews, which no test can reason about, so the part
 * that can be wrong - which items, in what order, and how many were left out - is
 * here, where a unit test can hold it.
 */
data class WidgetModel(
    /** Everything that needs attention, not just what fits. */
    val count: Int,
    /** How much food there is at all, so the empty state can say something true. */
    val total: Int,
    val rows: List<InventoryEntry>,
    /** How many did not fit. Never silently dropped. */
    val overflow: Int,
) {
    val isEmpty: Boolean get() = count == 0
}

object WidgetContent {

    /**
     * How many rows a 4x2 widget holds without clipping: two, plus the overflow
     * line. Three rows did not fit in 110dp and the third was cut in half.
     */
    const val MAX_ROWS = 2

    fun model(
        entries: List<InventoryEntry>,
        today: LocalDate,
        windowDays: Int,
        maxRows: Int = MAX_ROWS,
    ): WidgetModel {
        val attention = Urgency.sorted(entries, today, windowDays).filter {
            Urgency.tier(it, today, windowDays) in InventoryFiltering.ATTENTION
        }
        return WidgetModel(
            count = attention.size,
            total = entries.size,
            rows = attention.take(maxRows),
            overflow = (attention.size - maxRows).coerceAtLeast(0),
        )
    }
}
