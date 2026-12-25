package com.eyadmkv.pantryloop.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** How a food is tracked. Mirrors data-model.md Food.tracking_mode. */
enum class TrackingMode { QUANTITY, STOCK_STATE }

/** Stock-state value for foods tracked without a number. Mirrors data-model.md InventoryLot.stock_state. */
enum class StockState { PLENTY, LOW, OUT }

/** Append-only stock change kinds. Mirrors data-model.md InventoryMovement.kind. */
enum class MovementKind { PURCHASE, CONSUME, WASTE, ADJUSTMENT, TRANSFER }

/**
 * Units are a stable contract value, displayed through a localized label.
 * Free-text units are not accepted in this slice.
 */
enum class MeasureUnit(val code: String) {
    GRAM("g"),
    KILOGRAM("kg"),
    MILLILITER("ml"),
    LITER("l"),
    PIECE("pcs"),
    PACK("pack");

    companion object {
        fun fromCode(code: String?): MeasureUnit? = entries.firstOrNull { it.code == code }
    }
}

/** Date status for an item with a known expiry date. */
enum class ExpiryStatus { EXPIRED, EXPIRING_SOON, DATED, NO_DATE }

/** Order in which the inventory list is read, most urgent first. */
enum class UrgencyTier { EXPIRED, EXPIRING_SOON, OUT, LOW, LATER, NO_DATE }

/** Where a lot came from. A leftover is a lot with a source, not a separate entity (DEC-022). */
enum class LotSource { PURCHASE, LEFTOVER }

/** One physical lot, joined with its food definition and storage location. */
/**
 * What a place's own window would sensibly be, offered as the first choice when
 * someone opens it and applies only if they take it (DEC-042).
 *
 * Only the three places every pantry has an opinion about are here. A garage shelf
 * and a spice drawer inherit the window in settings on purpose: guessing a number
 * for a place nobody has thought about is worse than leaving it alone, and the
 * screen says which of the two it is doing.
 */
fun suggestedWindow(placeKey: String?): Int? = when (placeKey) {
    "fridge" -> 3
    "pantry" -> 7
    "freezer" -> 14
    else -> null
}

data class InventoryEntry(
    val lotId: String,
    val foodId: String,
    val name: String,
    val trackingMode: TrackingMode,
    val quantity: Double?,
    val unit: MeasureUnit?,
    val stockState: StockState?,
    val lowThreshold: Double?,
    val expiryDate: LocalDate?,
    val locationKey: String?,
    val locationName: String?,
    /** The place's row id, so Settings can count what is in a place exactly. */
    val locationId: String? = null,
    /** The place's own reminder window, or null when it inherits the global one. */
    val placeWindowDays: Int? = null,
    val categoryId: String? = null,
    val categoryKey: String? = null,
    val categoryName: String? = null,
    val source: LotSource = LotSource.PURCHASE,
    /** The day a leftover was cooked (DEC-032). Null on anything bought. */
    val madeOn: LocalDate? = null,
    /** The shelf life the person chose for this leftover (DEC-033). */
    val shelfLifeDays: Int? = null,
    val notes: String?,
    val openedAt: Long?,
    /** When the lot was created, for the "recently added" sort. */
    val createdAt: Long = 0L,
) {
    val isOut: Boolean
        get() = when (trackingMode) {
            TrackingMode.STOCK_STATE -> stockState == StockState.OUT
            TrackingMode.QUANTITY -> (quantity ?: 0.0) <= 0.0
        }

    val isLow: Boolean
        get() {
            return when (trackingMode) {
                TrackingMode.STOCK_STATE -> stockState == StockState.LOW
                TrackingMode.QUANTITY -> {
                    val q = quantity ?: 0.0
                    val threshold = lowThreshold ?: return false
                    q > 0.0 && q <= threshold
                }
            }
        }

    /**
     * The window that applies to this lot: the place's own if it has one, the one
     * in settings if it does not (DEC-042). One number cannot serve milk and frozen
     * meat, and the place is what tells them apart.
     */
    fun effectiveWindow(globalWindowDays: Int): Int = placeWindowDays ?: globalWindowDays

    fun expiryStatus(today: LocalDate, windowDays: Int): ExpiryStatus {
        val date = expiryDate ?: return ExpiryStatus.NO_DATE
        return when {
            date.isBefore(today) -> ExpiryStatus.EXPIRED
            ChronoUnit.DAYS.between(today, date) <= windowDays -> ExpiryStatus.EXPIRING_SOON
            else -> ExpiryStatus.DATED
        }
    }

    fun daysUntil(today: LocalDate): Long? =
        expiryDate?.let { ChronoUnit.DAYS.between(today, it) }

    /** Number and unit as one label, Western digits in both languages (DEC-030). */
    fun quantityLabel(): String? = when (trackingMode) {
        TrackingMode.STOCK_STATE -> null
        TrackingMode.QUANTITY -> quantity?.let { formatQuantity(it) }
    }

    companion object {
        fun formatQuantity(value: Double): String {
            val rounded = Math.round(value * 10.0) / 10.0
            return if (rounded == Math.floor(rounded)) {
                String.format(Locale.US, "%.0f", rounded)
            } else {
                String.format(Locale.US, "%.1f", rounded)
            }
        }
    }
}

/** A food definition with its active lots rolled up. Used to decide what to buy. */
data class FoodSummary(
    val foodId: String,
    val name: String,
    val trackingMode: TrackingMode,
    val defaultUnit: MeasureUnit?,
    val lowThreshold: Double?,
    val activeLotCount: Int,
    val totalQuantity: Double?,
    val anyOut: Boolean,
    val anyLow: Boolean,
    val soonestExpiry: LocalDate?,
)

/** A record in a lot's history, as shown on item details. */
data class MovementRecord(
    val id: String,
    val lotId: String,
    val kind: MovementKind,
    val quantityDelta: Double,
    val unit: MeasureUnit?,
    val fromState: StockState?,
    val toState: StockState?,
    val fromLocationId: String? = null,
    val toLocationId: String? = null,
    /** The place names as they were when this happened. */
    val fromLocationName: String? = null,
    val toLocationName: String? = null,
    val note: String?,
    val occurredAt: Long,
    /** Set on an undo: the movement this one cancels out. */
    val reversesMovementId: String? = null,
    /** Idempotency key a sync sends with this movement. */
    val clientMutationId: String? = null,
)

/** A named shopping list. */
data class ShoppingList(
    val id: String,
    val name: String,
)

/** One entry on the shopping list. */
data class ShoppingItem(
    val id: String,
    val listId: String,
    val name: String,
    val quantity: Double?,
    val unit: MeasureUnit?,
    val isChecked: Boolean,
    val foodId: String?,
    val createdAt: Long,
)

/** Why an item is suggested for the shopping list. */
enum class NeedReason { OUT, MISSING, LOW }

/** Something that should be bought, generated from current stock. */
data class ShoppingNeed(
    val foodId: String,
    val name: String,
    val quantity: Double?,
    val unit: MeasureUnit?,
    val reason: NeedReason,
)
