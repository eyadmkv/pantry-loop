package com.eyadmkv.pantryloop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.eyadmkv.pantryloop.domain.InventoryFilter
import com.eyadmkv.pantryloop.domain.InventorySort
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.domain.UrgencyTier

/**
 * The Inventory filter, held above the screen.
 *
 * screens.md §2 asks for search and filter state to survive a trip into an item
 * and back. A screen that owns this loses it as soon as the destination leaves
 * composition, so the holder is created where the navigation is, and the screen
 * only reads and writes it.
 */
@Stable
class InventoryFilterHolder(initial: InventoryFilter = InventoryFilter()) {
    var filter by mutableStateOf(initial)
}

/**
 * Saved as plain values, in order. A data class cannot go into a Bundle as it
 * is, so the fields are listed here once and read back into the same shape.
 */
private val HolderSaver = listSaver<InventoryFilterHolder, Any?>(
    save = { holder ->
        val filter = holder.filter
        listOf(
            filter.query,
            filter.useSoon,
            filter.categoryId,
            filter.locationId,
            filter.trackingMode?.name,
            filter.status?.name,
            filter.sort.name,
        )
    },
    restore = { values ->
        InventoryFilterHolder(
            InventoryFilter(
                query = values[0] as String? ?: "",
                useSoon = values[1] as Boolean? ?: false,
                categoryId = values[2] as String?,
                locationId = values[3] as String?,
                trackingMode = (values[4] as String?)?.let(TrackingMode::valueOf),
                status = (values[5] as String?)?.let(UrgencyTier::valueOf),
                sort = (values[6] as String?)?.let(InventorySort::valueOf) ?: InventorySort.URGENCY,
            ),
        )
    },
)

/** The filter as saved state: a rotation or a process restart keeps what was chosen. */
@Composable
fun rememberInventoryFilterHolder(
    initial: InventoryFilter = InventoryFilter(),
): InventoryFilterHolder = rememberSaveable(saver = HolderSaver) { InventoryFilterHolder(initial) }
