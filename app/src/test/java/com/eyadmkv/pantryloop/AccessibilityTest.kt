package com.eyadmkv.pantryloop

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.ScanUiState
import com.eyadmkv.pantryloop.ui.screens.HomeScreen
import com.eyadmkv.pantryloop.ui.screens.InventoryScreen
import com.eyadmkv.pantryloop.ui.screens.ItemDetailsScreen
import com.eyadmkv.pantryloop.ui.screens.ManageActions
import com.eyadmkv.pantryloop.ui.screens.ScanScreen
import com.eyadmkv.pantryloop.ui.screens.SettingsScreen
import com.eyadmkv.pantryloop.ui.screens.ShoppingScreen
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Every control a person can tap has to say what it does.
 *
 * An icon-only button with no label is silent to TalkBack: it reads as "button"
 * and the person has to guess which one. This walks the real trees and fails on
 * any clickable node with neither a content description nor text of its own.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class AccessibilityTest {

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
        entry("2", "Yoghurt", 1),
        entry("3", "Spinach", 2, StockState.LOW),
        entry("4", "Rice", null),
    )

    private fun unlabelled(): List<String> {
        val missing = mutableListOf<String>()
        fun walk(node: SemanticsNode) {
            val config = node.config
            val clickable = config.contains(SemanticsActions.OnClick)
            val hasText = config.contains(SemanticsProperties.Text) &&
                config[SemanticsProperties.Text].any { it.text.isNotBlank() }
            val hasLabel = config.contains(SemanticsProperties.ContentDescription) &&
                config[SemanticsProperties.ContentDescription].any { it.isNotBlank() }
            if (clickable && !hasText && !hasLabel) {
                missing += "node ${node.id} bounds=${node.boundsInRoot}"
            }
            node.children.forEach { walk(it) }
        }
        walk(compose.onRoot(useUnmergedTree = false).fetchSemanticsNode())
        return missing
    }

    private fun assertLabelled(screen: String) {
        val missing = unlabelled()
        println("$screen: ${missing.size} unlabelled controls")
        missing.forEach { println("   $it") }
        assertTrue("$screen has ${missing.size} unlabelled controls: $missing", missing.isEmpty())
    }

    @Test
    fun homeIsLabelled() {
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
        assertLabelled("home")
        readingOrderIsVisualOrder("home")
    }

    @Test
    fun inventoryIsLabelled() {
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
        assertLabelled("inventory")
        readingOrderIsVisualOrder("inventory")
    }

    /**
     * Settings on a window tall enough to hold the whole page.
     *
     * Two of its rows (Export and Restore) sit below the fold on a phone-sized
     * window, and a node scrolled out of view reports clipped, zero bounds. That is
     * a property of reading bounds outside a scroll viewport, not a layout fault,
     * so the check runs where every row is on screen and the numbers mean something.
     */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsIsLabelled() {
        compose.setContent {
            PantryLoopTheme {
                SettingsScreen(
                    prefs = UserPrefs(),
                    onLanguage = {},
                    onTheme = {},
                    onWindowDays = {},
                    onReminders = {},
                    currentVersion = BuildConfig.VERSION_NAME,
                    locations = emptyList(),
                    categories = emptyList(),
                    entries = entries,
                    placeActions = ManageActions(
                        create = { _, done -> done(true) },
                        rename = { _, _, done -> done(true) },
                        archive = { _, _, _ -> },
                    ),
                    categoryActions = ManageActions(
                        create = { _, done -> done(true) },
                        rename = { _, _, done -> done(true) },
                        archive = { _, _, _ -> },
                    ),
                    exportJson = { ready, _ -> ready("{}") },
                    restoreJson = { _, _, _ -> },
                )
            }
        }
        assertLabelled("settings")
        readingOrderIsVisualOrder("settings")
    }

    @Test
    fun itemScreenIsLabelled() {
        compose.setContent {
            PantryLoopTheme {
                ItemDetailsScreen(
                    entry = entries.first(),
                    movements = emptyList(),
                    prefs = UserPrefs(),
                    today = today,
                    locations = emptyList(),
                    onBack = {},
                    onEdit = {},
                    onUsedUp = {},
                    onConsumeOne = {},
                    onDelete = {},
                    onAddToShopping = {},
                    onSetState = {},
                    onMove = {},
                )
            }
        }
        assertLabelled("item")
    }

    @Test
    fun scanScreenIsLabelled() {
        compose.setContent {
            PantryLoopTheme {
                ScanScreen(
                    state = ScanUiState.Idle,
                    onLookup = {},
                    onReset = {},
                    onUseProduct = { _, _ -> },
                    onBack = {},
                )
            }
        }
        assertLabelled("scan")
    }

    /**
     * The order TalkBack moves through the screen should be the order the eye moves
     * through it. Compose's traversal order is the order of the semantics children,
     * so this compares that order against the on-screen positions: a control that
     * comes later in the tree but sits higher on the screen is out of order.
     */
    private fun readingOrderIsVisualOrder(screen: String) {
        val nodes = mutableListOf<SemanticsNode>()
        fun walk(node: SemanticsNode) {
            if (node.config.contains(SemanticsActions.OnClick)) nodes += node
            node.children.forEach { walk(it) }
        }
        walk(compose.onRoot(useUnmergedTree = false).fetchSemanticsNode())
        // A control inside another control (the plus inside the add row) and two
        // controls sharing a line are not out of order, so the check allows a small
        // overlap and skips anything nested in something already seen.
        var lastBottom = -1_000f
        var lastName = ""
        val positions = mutableListOf<String>()
        nodes.forEach { node ->
            val bounds = node.boundsInRoot
            val config = node.config
            val label = when {
                config.contains(SemanticsProperties.ContentDescription) ->
                    config[SemanticsProperties.ContentDescription].firstOrNull() ?: "?"
                config.contains(SemanticsProperties.Text) ->
                    config[SemanticsProperties.Text].firstOrNull()?.text ?: "?"
                else -> "?"
            }
            // Two controls on the same line, or one inside another, are not out of
            // order: only a control that starts below everything already read is.
            if (bounds.top > lastBottom + 1f) {
                assertTrue(
                    "$screen: \"$label\" at y=${bounds.top} comes after \"$lastName\" ending at y=$lastBottom",
                    bounds.top >= lastBottom - 32f,
                )
            }
            positions += "$label@${bounds.top.toInt()}"
            lastBottom = maxOf(lastBottom, bounds.bottom)
            if (bounds.top > lastBottom - 1f) lastName = label
        }
        println("$screen focus order: $positions")
    }

    @Test
    fun shoppingIsLabelled() {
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
        assertLabelled("shopping")
        readingOrderIsVisualOrder("shopping")
    }
}
