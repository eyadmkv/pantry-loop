package com.eyadmkv.pantryloop.domain

import com.eyadmkv.pantryloop.data.WasteRow

/**
 * What was thrown out in a month, as one line on Home (DEC-043).
 *
 * A count, not a sum: a pantry discards litres, pieces and packs, and adding them
 * gives a number that means nothing. "Four discarded" is true; "3.5 discarded" is not.
 *
 * The name is only there when one thing clearly leads. Two discards of the same thing
 * and strictly more than any other is a pattern; one discard, or a tie, is a fact about
 * a day and naming it reads as an accusation. So [topFood] is null unless that holds.
 */
data class WasteSummary(
    val count: Int = 0,
    val topFood: String? = null,
) {
    val isEmpty: Boolean get() = count == 0
}

/** How many discards of one thing make it worth naming. */
const val WASTE_LEADING_MIN = 2

fun summariseWaste(rows: List<WasteRow>): WasteSummary {
    if (rows.isEmpty()) return WasteSummary()
    val perFood = rows.groupingBy { it.foodName }.eachCount()
    val best = perFood.maxByOrNull { it.value } ?: return WasteSummary(rows.size)
    val tied = perFood.count { it.value == best.value } > 1
    val leader = if (best.value >= WASTE_LEADING_MIN && !tied) best.key else null
    return WasteSummary(count = rows.size, topFood = leader)
}
