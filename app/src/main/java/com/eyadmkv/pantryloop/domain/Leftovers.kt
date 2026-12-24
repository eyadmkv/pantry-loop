package com.eyadmkv.pantryloop.domain

import java.time.LocalDate

/**
 * Leftovers expire on their own rule (DEC-022, DEC-033).
 *
 * A leftover is an ordinary lot with `source = LEFTOVER`, so nothing downstream has
 * to learn a second kind of date: the day it was cooked plus a shelf life is turned
 * into the same `expiry_date` every other lot carries, and urgency, reminders, the
 * shopping suggestions and the widget keep working unchanged.
 *
 * These are the only three numbers the rule has, so they live here rather than being
 * spelled out again in the form.
 */
const val DEFAULT_LEFTOVER_SHELF_LIFE_DAYS = 3
const val MIN_LEFTOVER_SHELF_LIFE_DAYS = 1
const val MAX_LEFTOVER_SHELF_LIFE_DAYS = 14

/**
 * The day a leftover should be used by, or null when there is no day to count from.
 *
 * The shelf life is clamped rather than rejected: a value outside the range can only
 * arrive from a stale database or a future caller, and a date is a better answer
 * there than a crash or a silently missing row.
 */
fun leftoverExpiry(madeOn: LocalDate?, shelfLifeDays: Int): LocalDate? {
    val start = madeOn ?: return null
    val days = shelfLifeDays.coerceIn(MIN_LEFTOVER_SHELF_LIFE_DAYS, MAX_LEFTOVER_SHELF_LIFE_DAYS)
    return start.plusDays(days.toLong())
}

/**
 * A day the food was cooked, made safe.
 *
 * Nobody cooks tomorrow, so a future date is read as today rather than stored and
 * then reported as a date that cannot be right (DEC-032). Null means today too: the
 * form opens on today, so a missing value is the same intent.
 */
fun sanitiseMadeOn(candidate: LocalDate?, today: LocalDate): LocalDate =
    if (candidate == null || candidate.isAfter(today)) today else candidate

/**
 * The expiry a form should store, given what the person entered.
 *
 * The leftover rule only applies while the switch is on and no date was typed by
 * hand (DEC-034): a typed date always wins, and with the switch off the lot keeps
 * whatever date it has.
 */
fun expiryForSave(
    isLeftover: Boolean,
    madeOn: LocalDate?,
    shelfLifeDays: Int,
    typedExpiry: LocalDate?,
): LocalDate? = if (isLeftover && typedExpiry == null) {
    leftoverExpiry(madeOn, shelfLifeDays)
} else {
    typedExpiry
}
