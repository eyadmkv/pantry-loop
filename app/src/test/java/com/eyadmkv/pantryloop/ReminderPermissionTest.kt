package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.ui.screens.reminderPermissionNeeded
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * When the reminders switch has to ask for notification permission.
 *
 * Android 13 is the first version that needs the runtime grant. Below it, and when
 * the grant is already there, asking would be noise. Turning reminders off never asks.
 */
class ReminderPermissionTest {

    @Test
    fun android13AsksWhenTurningOnWithoutTheGrant() {
        assertTrue(reminderPermissionNeeded(sdk = 33, granted = false, enabling = true))
        assertTrue(reminderPermissionNeeded(sdk = 34, granted = false, enabling = true))
    }

    @Test
    fun android13DoesNotAskWhenTheGrantIsThere() {
        assertFalse(reminderPermissionNeeded(sdk = 34, granted = true, enabling = true))
    }

    @Test
    fun olderAndroidHasNoRuntimeGrantToAskFor() {
        assertFalse(reminderPermissionNeeded(sdk = 30, granted = false, enabling = true))
        assertFalse(reminderPermissionNeeded(sdk = 26, granted = false, enabling = true))
    }

    @Test
    fun turningRemindersOffNeverAsks() {
        assertFalse(reminderPermissionNeeded(sdk = 34, granted = false, enabling = false))
    }
}
