package com.eyadmkv.pantryloop

import androidx.test.core.app.ApplicationProvider
import com.eyadmkv.pantryloop.reminders.ItemReminderWorker
import com.eyadmkv.pantryloop.ui.Route
import com.eyadmkv.pantryloop.ui.deepLinkFor
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The reminder has to open the item it is about, not the front door (DEC-046). The
 * intent is built by the same function the worker posts, so this reads the uri the
 * tap would carry.
 */
@RunWith(RobolectricTestRunner::class)
class ReminderDeepLinkTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun theTapCarriesTheItemItIsAbout() {
        val intent = ItemReminderWorker.itemIntent(context, "lot-42")
        assertEquals("pantryloop://item/lot-42", intent.dataString)
        assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
        assertEquals(MainActivity::class.java.name, intent.component?.className)
    }

    @Test
    fun theTapLandsOnThatItem() {
        val intent = ItemReminderWorker.itemIntent(context, "lot-42")
        assertEquals(Route.Details("lot-42"), deepLinkFor(intent.dataString).route)
    }

    @Test
    fun twoItemsDoNotShareOneLink() {
        val first = ItemReminderWorker.itemIntent(context, "lot-1").dataString
        val second = ItemReminderWorker.itemIntent(context, "lot-2").dataString
        assertEquals("pantryloop://item/lot-1", first)
        assertEquals("pantryloop://item/lot-2", second)
    }
}
