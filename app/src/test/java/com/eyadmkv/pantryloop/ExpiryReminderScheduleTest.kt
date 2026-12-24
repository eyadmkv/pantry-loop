package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.reminders.ExpiryReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * When a reminder fires, without WorkManager.
 *
 * The job's delay is only as good as the moment it is computed from, and that
 * moment is `fireAt`, which is a pure function. These are the cases that matter:
 * the day the item enters the window, and the item that is already inside it.
 */
class ExpiryReminderScheduleTest {

    private val morning = LocalDateTime.of(2026, 12, 24, 8, 0)

    @Test
    fun firesAtNineOnTheDayTheItemEntersTheWindow() {
        val expiry = LocalDate.of(2026, 12, 30)
        val at = ExpiryReminders.fireAt(expiry, windowDays = 3, now = morning)
        assertEquals(LocalDateTime.of(2026, 12, 27, 9, 0), at)
    }

    @Test
    fun aZeroWindowFiresOnTheExpiryDayItself() {
        val expiry = LocalDate.of(2026, 12, 30)
        val at = ExpiryReminders.fireAt(expiry, windowDays = 0, now = morning)
        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), at)
    }

    @Test
    fun anItemAlreadyInsideTheWindowFiresWithinTheHourNotInThePast() {
        val expiry = LocalDate.of(2026, 12, 25)
        val at = ExpiryReminders.fireAt(expiry, windowDays = 3, now = morning)
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 0), at)
        assertTrue(at.isAfter(morning))
    }

    @Test
    fun anItemThatExpiredLongAgoStillFiresInTheFuture() {
        val expiry = LocalDate.of(2026, 11, 1)
        val now = LocalDateTime.of(2026, 12, 24, 8, 37)
        val at = ExpiryReminders.fireAt(expiry, windowDays = 3, now = now)
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 0), at)
        assertTrue(at.isAfter(now))
    }

    @Test
    fun theHourItFallsBackToHasNoMinutesOrSeconds() {
        val now = LocalDateTime.of(2026, 12, 24, 23, 15, 30)
        val at = ExpiryReminders.fireAt(LocalDate.of(2026, 12, 1), windowDays = 3, now = now)
        assertEquals(LocalDateTime.of(2026, 12, 25, 0, 0), at)
    }
}
