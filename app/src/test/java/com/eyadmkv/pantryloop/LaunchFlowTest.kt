package com.eyadmkv.pantryloop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.core.app.ApplicationProvider
import com.eyadmkv.pantryloop.data.AppDatabase
import com.eyadmkv.pantryloop.data.AppLanguage
import com.eyadmkv.pantryloop.data.AppTheme
import com.eyadmkv.pantryloop.data.BackupCodec
import com.eyadmkv.pantryloop.data.InventoryRepository
import com.eyadmkv.pantryloop.domain.LotSource
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.PantryApp
import com.eyadmkv.pantryloop.ui.PantryViewModel
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import com.eyadmkv.pantryloop.ui.theme.ProvideAppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The app as a person meets it: the real Application, the real database, the real
 * first composition. Every other test in this project renders a screen with data
 * handed to it; this is the only place that proves the app starts.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PantryApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class LaunchFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartsAndRendersTheFirstScreen() {
        // Application.onCreate ran, the container built, the database opened, the
        // ViewModel subscribed and the first frame was drawn. The Home subtitle is
        // only on Home, so it proves which screen the app landed on.
        compose.waitUntil(timeoutMillis = 10_000) { count("Local to this device") > 0 }
        assertTrue(dump(), count("Local to this device") > 0)
    }

    /**
     * One back is one screen. The add screen is the place a person most often
     * changes their mind, and the list behind it must be exactly where they left it.
     */
    @Test
    fun backFromAddReturnsToTheList() {
        compose.waitUntil(timeoutMillis = 10_000) { count("Add item") > 0 }
        compose.onAllNodesWithText("Add item")[0].performClick()
        compose.waitForIdle()
        val addTree = dump()
        assertTrue("tapping Add item did not open the form:\n" + addTree, count("Save") > 0)
        pressBack()
        compose.waitForIdle()
        val afterTree = dump()
        val finishing = compose.activity.isFinishing
        assertTrue(
            "back on the add screen did not return to the list; activity finishing=" + finishing +
                "\n" + afterTree,
            count("Save") == 0 && !finishing,
        )
    }

    /**
     * Back from a deep screen lands on the list it came from, not out of the app and
     * not two screens up.
     */
    @Test
    fun backFromItemDetailsLandsOnTheList() = runBlocking {
        addMilkThroughTheUi()
        compose.waitUntil(timeoutMillis = 10_000) { count("Inventory") > 0 }
        compose.onAllNodesWithText("Inventory")[0].performClick()
        compose.waitForIdle()

        // Room emits its invalidation on a background executor, so the row arrives a
        // moment after the write. Pump the looper and the compose clock until it does.
        var shown = false
        var tries = 0
        while (!shown && tries < 80) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.waitForIdle()
            shown = count("Milk") > 0
            if (!shown) {
                Thread.sleep(50)
                tries++
            }
        }
        assertTrue("the item never reached the list; tries=" + tries + dump(), shown)
        compose.onAllNodesWithText("Milk")[0].performClick()
        compose.waitForIdle()
        assertTrue("tapping the row did not open the item:" + dump(), count("Search food") == 0)
        pressBack()
        compose.waitForIdle()
        assertTrue("back from the item did not land on the list:\n" + dump(), count("Milk") > 0)
    }

    private fun dump(): String = compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 14)

    /** Adds an item the way a person does, and waits for the row to appear. */
    private fun addMilkThroughTheUi() {
        compose.waitUntil(timeoutMillis = 10_000) { count("Add item") > 0 }
        compose.onAllNodesWithText("Add item")[0].performClick()
        compose.waitUntil(timeoutMillis = 10_000) { count("Save") > 0 }
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Milk")
        compose.waitForIdle()
        compose.onAllNodesWithText("Save")[0].performClick()
        var shown = false
        var tries = 0
        while (!shown && tries < 80) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.waitForIdle()
            shown = count("Milk") > 0
            if (!shown) {
                Thread.sleep(50)
                tries++
            }
        }
        assertTrue("the item was saved but never reached the list; tries=" + tries + dump(), shown)
    }

    private fun count(text: String): Int =
        compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun pressBack() {
        compose.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()
    }
}

/**
 * The same launch at 1.5x text in Arabic. The content is built by hand here
 * because the language and the scale are what is being tested, not the Activity.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = PantryApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class LaunchArabicLargeTextTest {

    @get:Rule
    val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    fun appStartsInArabicAtLargeText() {
        compose.setContent {
            val vm: PantryViewModel = viewModel()
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, 1.5f)) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    PantryLoopTheme(theme = AppTheme.LIGHT) {
                        PantryApp(vm = vm, deepLink = null, onDeepLinkHandled = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        val tree = compose.onRoot(useUnmergedTree = true).printToString(maxDepth = 12)
        assertTrue(tree, compose.onAllNodesWithText("الرئيسية").fetchSemanticsNodes().isNotEmpty())
        val app = ApplicationProvider.getApplicationContext<PantryApplication>()
        assertNotNull(app.container)
    }
}

/**
 * A backup, a wiped database, and the restore. This is the path where a bug costs
 * a person their whole pantry.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupRoundTripTest {

    private val name = "flow-test.db"
    private var db: AppDatabase? = null

    @After
    fun tearDown() {
        db?.close()
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(name)
    }

    private fun open(): AppDatabase {
        val built = AppDatabase.build(ApplicationProvider.getApplicationContext(), name)
        db = built
        return built
    }

    @Test
    fun backupRestoresItemsWithPlaceQuantityDateLeftoverAndSource() = runTest {
        val first = open()
        val repo = InventoryRepository(first)
        repo.ensureSeeded()
        val fridge = repo.snapshot().locations.first { it.key == "fridge" }
        val shelf = repo.createLocation("Shelf")
        assertNotNull(shelf)

        repo.addItem(
            name = "Greek yoghurt",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = LocalDate.of(2026, 12, 24),
            locationId = fridge.id,
        )
        repo.addItem(
            name = "Chicken curry",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = LocalDate.of(2026, 12, 28),
            locationId = shelf,
            notes = "made on Sunday",
            source = LotSource.LEFTOVER,
            madeOn = LocalDate.of(2026, 12, 26),
            shelfLifeDays = 3,
        )

        val before = repo.observeInventory().first()
        assertEquals(2, before.size)
        val json = BackupCodec.encode(repo.snapshot())

        // Wipe the way a reinstall would: close the database, delete the file.
        first.close()
        db = null
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(name)

        val second = open()
        val restored = InventoryRepository(second)
        restored.replaceAll(BackupCodec.decode(json))

        val after = restored.observeInventory().first()
        assertEquals(before.size, after.size)

        val yoghurt = after.first { it.name == "Greek yoghurt" }
        assertEquals(2.0, yoghurt.quantity ?: 0.0, 0.0001)
        assertEquals(MeasureUnit.PIECE, yoghurt.unit)
        assertEquals(LocalDate.of(2026, 12, 24), yoghurt.expiryDate)
        assertEquals(fridge.id, yoghurt.locationId)
        assertEquals(LotSource.PURCHASE, yoghurt.source)

        val curry = after.first { it.name == "Chicken curry" }
        assertEquals(shelf, curry.locationId)
        assertEquals(LotSource.LEFTOVER, curry.source)
        assertEquals("made on Sunday", curry.notes)
        assertEquals(LocalDate.of(2026, 12, 28), curry.expiryDate)
        // The made-on date is what makes a leftover a leftover, and it lives on the
        // lot row rather than on the entry, so it is read back from the snapshot.
        assertTrue(restored.snapshot().lots.any { it.madeOn == "2026-12-26" })

        // The place a person created is still there, with its name.
        assertTrue(restored.snapshot().locations.any { it.name == "Shelf" })
    }
}
