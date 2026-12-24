package com.eyadmkv.pantryloop.domain

/**
 * Turns current stock into the things that should be bought.
 *
 * Rules (product/decisions.md DEC-023, product/feature-specifications.md):
 *  - An item that is out is suggested.
 *  - A food with no active lots at all is missing and is suggested.
 *  - An item at or below its low threshold is suggested as low.
 *  - Nothing is added to the list automatically; the suggestion is offered and the
 *    user accepts it.
 */
object ShoppingGenerator {

    fun needs(foods: List<FoodSummary>): List<ShoppingNeed> {
        val needs = mutableListOf<ShoppingNeed>()
        for (food in foods) {
            val reason = reasonFor(food) ?: continue
            needs += ShoppingNeed(
                foodId = food.foodId,
                name = food.name,
                quantity = suggestedQuantity(food, reason),
                unit = food.defaultUnit,
                reason = reason,
            )
        }
        return needs.sortedWith(
            compareBy<ShoppingNeed> { it.reason.ordinal }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
        )
    }

    private fun reasonFor(food: FoodSummary): NeedReason? = when {
        food.activeLotCount == 0 -> NeedReason.MISSING
        food.anyOut -> NeedReason.OUT
        food.anyLow -> NeedReason.LOW
        food.trackingMode == TrackingMode.QUANTITY -> {
            val threshold = food.lowThreshold
            val total = food.totalQuantity ?: 0.0
            when {
                total <= 0.0 -> NeedReason.OUT
                threshold != null && total <= threshold -> NeedReason.LOW
                else -> null
            }
        }
        else -> null
    }

    /** Buy back to a sensible amount: the low threshold when one is set, otherwise one unit. */
    private fun suggestedQuantity(food: FoodSummary, reason: NeedReason): Double? = when (reason) {
        NeedReason.MISSING -> null
        else -> food.lowThreshold ?: 1.0
    }
}
