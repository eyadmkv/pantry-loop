package com.eyadmkv.pantryloop

import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsNode
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.screens.HomeScreen
import com.eyadmkv.pantryloop.ui.screens.InventoryScreen
import com.eyadmkv.pantryloop.ui.screens.ShoppingScreen
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * The four main screens at the largest text size Android offers.
 *
 * A row that grows into its neighbour, a button whose word is cut in half, text
 * that runs under a trailing icon: none of that shows at the default scale, and
 * all of it shows for the people who need the scale raised.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class DynamicTypeTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today: LocalDate = LocalDate.of(2026, 12, 24)

    private fun entry(id: String, name: String, days: Long?, state: StockState? = null) = InventoryEntry(
        lotId = id,
        foodId = "food-$id",
        name = name,
        trackingMode = if (state != null) TrackingMode.STOCK_STATE else TrackingMode.QUANTITY,
        quantity = if (state != null) null else 2.0,
        unit = if (state != null) null else MeasureUnit.PIECE,
        stockState = state,
        lowThreshold = null,
        expiryDate = days?.let { today.plusDays(it) },
        locationKey = null,
        locationName = "Fridge",
        notes = null,
        openedAt = null,
        createdAt = 0L,
    )

    private val entries = listOf(
        entry("1", "Milk", -2),
        entry("2", "Greek yoghurt", 1),
        entry("3", "Spinach", 2, StockState.LOW),
        entry("4", "Basmati rice", null),
    )

    /**
     * The picture is for a person; this is the part that fails.
     *
     * A row that grows into its neighbour, a label that runs under the control
     * beside it, text pushed off the window: all of it looks like a screenshot
     * nobody opens twice. This walks the real tree at the scale the test set, and
     * every leaf that draws text must sit inside the window and must not overlap
     * another leaf that draws text. Parents are skipped, because a row always
     * contains its own text and that is not a collision.
     */
    private fun assertNothingCollides(screen: String) {
        val root = compose.onRoot(useUnmergedTree = false).fetchSemanticsNode()
        val window = root.boundsInRoot
        val leaves = mutableListOf<Pair<String, androidx.compose.ui.geometry.Rect>>()

        fun walk(node: SemanticsNode) {
            val config = node.config
            val hasText = config.contains(SemanticsProperties.Text) &&
                config[SemanticsProperties.Text].any { it.text.isNotBlank() }
            val childHasText = node.children.any { child ->
                child.config.contains(SemanticsProperties.Text)
            }
            if (hasText && !childHasText) {
                val label = config[SemanticsProperties.Text].joinToString("|") { it.text }
                leaves += label to node.boundsInRoot
            }
            node.children.forEach { walk(it) }
        }
        walk(root)

        leaves.forEach { (label, b) ->
            assertTrue(
                "$screen at fontScale 2.0: \"$label\" runs past the window ($b inside $window)",
                b.left >= window.left - 1f && b.right <= window.right + 1f &&
                    b.top >= window.top - 1f && b.bottom <= window.bottom + 1f,
            )
        }
        for (i in leaves.indices) {
            for (j in i + 1 until leaves.size) {
                val (labelA, a) = leaves[i]
                val (labelB, b) = leaves[j]
                val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
                val overlapY = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
                assertTrue(
                    "$screen at fontScale 2.0: \"$labelA\" and \"$labelB\" overlap by " +
                        "${overlapX.toInt()}x${overlapY.toInt()} px",
                    overlapX <= 1f || overlapY <= 1f,
                )
            }
        }
        println("TYPE[$screen] ${leaves.size} text leaves, no collisions, none outside the window")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        assertNothingCollides(name)
        val view: View = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("../screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun atLargestScale() {
        RuntimeEnvironment.setFontScale(2.0f)
    }

    @Test
    fun homeAtLargestText() {
        atLargestScale()
        compose.setContent {
            PantryLoopTheme {
                HomeScreen(
                    entries = entries,
                    needs = emptyList(),
                    shoppingItems = emptyList(),
                    prefs = UserPrefs(),
                    today = today,
                    onOpenItem = {},
                    onAddItem = {},
                    onOpenInventory = {},
                    onOpenShopping = {},
                )
            }
        }
        capture("type-home-2x.png")
    }

    @Test
    fun inventoryAtLargestText() {
        atLargestScale()
        compose.setContent {
            PantryLoopTheme {
                InventoryScreen(
                    entries = entries,
                    categories = emptyList(),
                    prefs = UserPrefs(),
                    today = today,
                    onOpenItem = {},
                    onAddItem = {},
                )
            }
        }
        capture("type-inventory-2x.png")
    }

    @Test
    fun settingsAtLargestText() {
        atLargestScale()
        compose.setContent {
            PantryLoopTheme {
                com.eyadmkv.pantryloop.ui.screens.SettingsScreen(
                    prefs = UserPrefs(),
                    onLanguage = {},
                    onTheme = {},
                    onWindowDays = {},
                    onReminders = {},
                    currentVersion = BuildConfig.VERSION_NAME,
                    workspaces = listOf(
                        com.eyadmkv.pantryloop.data.WorkspaceEntity(
                            id = "local",
                            name = "Personal",
                            type = "personal",
                            createdAt = 0L,
                            updatedAt = 0L,
                        ),
                    ),
                    locations = emptyList(),
                    categories = emptyList(),
                    entries = entries,
                    placeActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                        create = { _, done -> done(true) },
                        rename = { _, _, done -> done(true) },
                        archive = { _, _, _ -> },
                    ),
                    categoryActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                        create = { _, done -> done(true) },
                        rename = { _, _, done -> done(true) },
                        archive = { _, _, _ -> },
                    ),
                    exportJson = { ready, _ -> ready("{}") },
                    restoreJson = { _, _, _ -> },
                )
            }
        }
        capture("type-settings-2x.png")
    }

    @Test
    fun shoppingAtLargestText() {
        atLargestScale()
        compose.setContent {
            PantryLoopTheme {
                ShoppingScreen(
                    items = emptyList(),
                    needs = emptyList(),
                    onAdd = {},
                    onToggle = {},
                    onRemove = {},
                    onAddNeed = {},
                    onAddAllNeeds = {},
                    onConvert = {},
                    onClearChecked = {},
                )
            }
        }
        capture("type-shopping-2x.png")
    }
}
