package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.domain.DEFAULT_LEFTOVER_SHELF_LIFE_DAYS
import com.eyadmkv.pantryloop.domain.MAX_LEFTOVER_SHELF_LIFE_DAYS
import com.eyadmkv.pantryloop.domain.MIN_LEFTOVER_SHELF_LIFE_DAYS
import com.eyadmkv.pantryloop.domain.expiryForSave
import com.eyadmkv.pantryloop.domain.leftoverExpiry
import com.eyadmkv.pantryloop.domain.sanitiseMadeOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * The leftover rule on its own (DEC-032 to DEC-034). A render cannot prove a date,
 * so the arithmetic lives in a pure function and is checked here.
 */
class LeftoverTest {

    private val today = LocalDate.of(2026, 12, 24)

    @Test
    fun theDefaultShelfLifeIsThreeDaysFromTheDayItWasCooked() {
        assertEquals(3, DEFAULT_LEFTOVER_SHELF_LIFE_DAYS)
        assertEquals(today.plusDays(3), leftoverExpiry(today, DEFAULT_LEFTOVER_SHELF_LIFE_DAYS))
    }

    @Test
    fun theEndsOfTheRangeAreInclusiveAndOutsideIsClamped() {
        assertEquals(today.plusDays(1), leftoverExpiry(today, MIN_LEFTOVER_SHELF_LIFE_DAYS))
        assertEquals(today.plusDays(14), leftoverExpiry(today, MAX_LEFTOVER_SHELF_LIFE_DAYS))
        // A zero or a negative can only come from a stale row; one day is the floor.
        assertEquals(today.plusDays(1), leftoverExpiry(today, 0))
        assertEquals(today.plusDays(1), leftoverExpiry(today, -5))
        assertEquals(today.plusDays(14), leftoverExpiry(today, 99))
    }

    @Test
    fun aLeftoverCookedDaysAgoIsAlreadyOlderByThatManyDays() {
        val cooked = today.minusDays(2)
        assertEquals(today.plusDays(1), leftoverExpiry(cooked, 3))
        // Cooked long enough ago with a short shelf life, the answer is in the past,
        // which is what makes it read as expired rather than quietly fresh.
        assertEquals(today.minusDays(9), leftoverExpiry(today.minusDays(10), 1))
    }

    @Test
    fun withoutADayThereIsNoDerivedDate() {
        assertNull(leftoverExpiry(null, 3))
    }

    @Test
    fun aDayInTheFutureReadsAsToday() {
        assertEquals(today, sanitiseMadeOn(today.plusDays(1), today))
        assertEquals(today, sanitiseMadeOn(null, today))
        assertEquals(today.minusDays(4), sanitiseMadeOn(today.minusDays(4), today))
    }

    @Test
    fun aTypedDateWinsAndTheSwitchOffKeepsWhatWasTyped() {
        val typed = today.plusDays(9)
        // Leftover on, no date typed: the rule decides.
        assertEquals(today.plusDays(3), expiryForSave(true, today, 3, null))
        // Leftover on, a date typed: the person decided, so keep it.
        assertEquals(typed, expiryForSave(true, today, 3, typed))
        // Leftover off: nothing is derived, including nothing at all.
        assertEquals(typed, expiryForSave(false, today, 3, typed))
        assertNull(expiryForSave(false, today, 3, null))
    }
}
