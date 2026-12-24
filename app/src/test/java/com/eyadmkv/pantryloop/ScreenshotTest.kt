package com.eyadmkv.pantryloop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.eyadmkv.pantryloop.ui.components.IosActionSheetCard
import com.eyadmkv.pantryloop.ui.components.IosAlertCard
import com.eyadmkv.pantryloop.ui.components.StockLedgerRow
import androidx.compose.ui.test.onRoot
import com.eyadmkv.pantryloop.R
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import com.eyadmkv.pantryloop.data.AppLanguage
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.MovementRecord
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.screens.AddEditScreen
import com.eyadmkv.pantryloop.ui.screens.HomeScreen
import com.eyadmkv.pantryloop.ui.screens.SettingsScreen
import com.eyadmkv.pantryloop.ui.screens.InventoryScreen
import com.eyadmkv.pantryloop.ui.screens.ItemDetailsScreen
import com.eyadmkv.pantryloop.ui.screens.ShoppingScreen
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.padding
import com.eyadmkv.pantryloop.data.AppTheme
import com.eyadmkv.pantryloop.ui.PantryScaffold
import com.eyadmkv.pantryloop.ui.Route
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import com.eyadmkv.pantryloop.ui.theme.ProvideAppLanguage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Renders the real screens to PNGs on the JVM so the layout can be inspected
 * without a device. This is a rendering harness, not an instrumented test.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today: LocalDate = LocalDate.of(2026, 12, 23)

    /**
     * A fixed instant on the fixture's own clock, so every rendered date agrees
     * with `today` instead of with the machine's calendar.
     */
    private fun at(date: LocalDate, hour: Int): Long =
        date.atTime(hour, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val entries = listOf(
        entry("1", "Milk", TrackingMode.QUANTITY, 1.0, MeasureUnit.LITER, today.minusDays(2), "loc-fridge", "pantry", "fridge"),
        entry("2", "Yoghurt", TrackingMode.QUANTITY, 3.0, MeasureUnit.PACK, today.plusDays(1), "loc-fridge", "pantry", "fridge"),
        entry("3", "Eggs", TrackingMode.QUANTITY, 0.0, MeasureUnit.PIECE, null, "loc-fridge", "pantry", "fridge"),
        entry("4", "Spinach", TrackingMode.STOCK_STATE, null, null, today.plusDays(2), "loc-fridge", "pantry", "fridge", StockState.LOW),
        entry("5", "Basmati rice", TrackingMode.QUANTITY, 2.0, MeasureUnit.KILOGRAM, null, "loc-pantry", "pantry", null),
        entry("6", "Olive oil", TrackingMode.QUANTITY, 1.0, MeasureUnit.LITER, today.plusDays(40), "loc-pantry", "pantry", null),
        entry("7", "Bread", TrackingMode.STOCK_STATE, null, null, today, "loc-pantry", "pantry", null, StockState.PLENTY),
        entry("8", "Tomato paste", TrackingMode.QUANTITY, 2.0, MeasureUnit.PACK, today.minusDays(9), "loc-pantry", "pantry", null),
        entry("9", "Lentils", TrackingMode.QUANTITY, 1.0, MeasureUnit.KILOGRAM, null, "loc-pantry", "pantry", null),
        entry("10", "Frozen peas", TrackingMode.QUANTITY, 1.0, MeasureUnit.PACK, today.plusDays(120), "loc-freezer", "freezer", null),
    )

    private val arabicEntries = listOf(
        entry("1", "حليب", TrackingMode.QUANTITY, 1.0, MeasureUnit.LITER, today.minusDays(2), "loc-fridge", "pantry", "fridge"),
        entry("2", "زبادي", TrackingMode.QUANTITY, 3.0, MeasureUnit.PACK, today.plusDays(1), "loc-fridge", "pantry", "fridge"),
        entry("3", "بيض", TrackingMode.QUANTITY, 0.0, MeasureUnit.PIECE, null, "loc-fridge", "pantry", "fridge"),
        entry("4", "سبانخ", TrackingMode.STOCK_STATE, null, null, today.plusDays(2), "loc-fridge", "pantry", "fridge", StockState.LOW),
        entry("5", "أرز بسمتي", TrackingMode.QUANTITY, 2.0, MeasureUnit.KILOGRAM, null, "loc-pantry", "pantry", null),
        entry("6", "زيت زيتون", TrackingMode.QUANTITY, 1.0, MeasureUnit.LITER, today.plusDays(40), "loc-pantry", "pantry", null),
        entry("7", "خبز بلدي", TrackingMode.STOCK_STATE, null, null, today, "loc-pantry", "pantry", null, StockState.PLENTY),
        entry("8", "معجون طماطم", TrackingMode.QUANTITY, 2.0, MeasureUnit.PACK, today.minusDays(9), "loc-pantry", "pantry", null),
    )

    private fun entry(
        id: String,
        name: String,
        mode: TrackingMode,
        quantity: Double?,
        unit: MeasureUnit?,
        expiry: LocalDate?,
        locationId: String,
        locationKey: String?,
        unused: String?,
        state: StockState? = null,
        source: com.eyadmkv.pantryloop.domain.LotSource = com.eyadmkv.pantryloop.domain.LotSource.PURCHASE,
    ) = InventoryEntry(
        lotId = "lot-$id",
        foodId = "food-$id",
        name = name,
        trackingMode = mode,
        quantity = quantity,
        unit = unit,
        stockState = state,
        lowThreshold = null,
        expiryDate = expiry,
        locationKey = when (locationId) {
            "loc-fridge" -> "fridge"
            "loc-freezer" -> "freezer"
            else -> "pantry"
        },
        locationName = null,
        categoryId = when (id) {
            "1", "2", "4" -> "cat-dairy"
            "3", "6" -> "cat-other"
            "5", "9" -> "cat-grains"
            "7", "8" -> "cat-produce"
            "10" -> "cat-frozen"
            else -> null
        },
        categoryKey = null,
        categoryName = null,
        notes = null,
        openedAt = null,
        source = source,
    )

    private val categories = listOf(
        CategoryEntity("cat-produce", "produce", null, 0),
        CategoryEntity("cat-dairy", "dairy", null, 1),
        CategoryEntity("cat-grains", "grains", null, 2),
        CategoryEntity("cat-protein", "protein", null, 3),
        CategoryEntity("cat-frozen", "frozen", null, 4),
        CategoryEntity("cat-other", "other", null, 5),
    )

    private val locations = listOf(
        StorageLocationEntity("loc-pantry", "pantry", null, 0),
        StorageLocationEntity("loc-fridge", "fridge", null, 1),
        StorageLocationEntity("loc-freezer", "freezer", null, 2),
    )

    private val shopping = listOf(
        ShoppingItem("s1", "list-shopping", "Milk", 1.0, MeasureUnit.LITER, false, "food-1", 1),
        ShoppingItem("s2", "list-shopping", "Eggs", 12.0, MeasureUnit.PIECE, false, "food-3", 2),
        ShoppingItem("s3", "list-shopping", "Bread", null, null, false, "food-7", 3),
        ShoppingItem("s4", "list-shopping", "Tea", null, null, true, null, 4),
    )

    private fun save(bitmap: Bitmap, name: String) {
        val dir = File("../screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, name)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    /**
     * Draws the activity's decor view straight into a bitmap. Compose's own
     * captureToImage waits on a redraw that never arrives under Robolectric, so
     * the drawing is done here instead.
     */
    private fun capture(name: String) {
        compose.waitForIdle()
        val view: View = compose.activity.window.decorView
        if (view.width == 0 || view.height == 0) {
            val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(2337, View.MeasureSpec.EXACTLY)
            view.measure(widthSpec, heightSpec)
            view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        save(bitmap, name)
    }

    @Test
    fun inventoryNormalFont() {
        compose.setContent {
            PantryLoopTheme {
                InventoryScreen(
                    entries = entries,
                    categories = categories,
                    prefs = UserPrefs(),
                    today = today,
                    onOpenItem = {},
                    onAddItem = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        capture("inventory-en-normal.png")
    }

    @Test
    fun inventoryLargeFont() {
        compose.setContent {
            PantryLoopTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, 2.0f),
                ) {
                    InventoryScreen(
                        entries = entries,
                        categories = categories,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("inventory-en-large-font.png")
    }

    @Test
    fun inventoryArabicRtl() {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                PantryLoopTheme {
                    InventoryScreen(
                        entries = arabicEntries,
                        categories = categories,
                        prefs = UserPrefs(language = AppLanguage.ARABIC),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("inventory-ar-rtl.png")
    }

    @Test
    fun shoppingList() {
        compose.setContent {
            PantryLoopTheme {
                ShoppingScreen(
                    items = shopping,
                    needs = emptyList(),
                    onAdd = {},
                    onToggle = {},
                    onRemove = {},
                    onAddNeed = {},
                    onAddAllNeeds = {},
                    onConvert = {},
                    onClearChecked = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        capture("shopping-en.png")
    }

    @Test
    fun inventoryFilteredByCategory() {
        compose.setContent {
            PantryLoopTheme {
                InventoryScreen(
                    entries = entries,
                    categories = categories,
                    prefs = UserPrefs(),
                    today = today,
                    onOpenItem = {},
                    onAddItem = {},
                    initialCategoryId = "cat-dairy",
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        capture("inventory-categories.png")
    }

    @Test
    fun itemDetailsWithMove() {
        val entry = entries.first { it.name == "Yoghurt" }
        val history = listOf(
            MovementRecord(
                id = "m1",
                lotId = entry.lotId,
                kind = MovementKind.PURCHASE,
                quantityDelta = 3.0,
                unit = MeasureUnit.PACK,
                fromState = null,
                toState = null,
                note = null,
                occurredAt = at(today.minusDays(6), 17),
            ),
            MovementRecord(
                id = "m2",
                lotId = entry.lotId,
                kind = MovementKind.TRANSFER,
                quantityDelta = 0.0,
                unit = null,
                fromState = null,
                toState = null,
                fromLocationId = "loc-pantry",
                toLocationId = "loc-fridge",
                note = null,
                occurredAt = at(today.minusDays(2), 10),
            ),
        )
        compose.setContent {
            PantryLoopTheme {
                ItemDetailsScreen(
                    entry = entry,
                    movements = history,
                    prefs = UserPrefs(),
                    today = today,
                    locations = locations,
                    onBack = {},
                    onEdit = {},
                    onUsedUp = {},
                    onConsumeOne = {},
                    onDelete = {},
                    onAddToShopping = {},
                    onSetState = {},
                    onMove = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        capture("item-details.png")
    }

    private val leftover = entry(
        "11", "Leftover pasta", TrackingMode.QUANTITY, 1.0, MeasureUnit.PACK,
        today.plusDays(1), "loc-fridge", "pantry", "fridge", null,
        com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
    )

    /**
     * DEC-022: a leftover is a lot with a source. The group label names the
     * place, so the row's second line adds only what the label does not say:
     * "Leftover", never "Fridge · Leftover" under a FRIDGE label.
     */
    @Test
    fun leftoverRowReadsFridgeLeftover() {
        compose.setContent {
            PantryLoopTheme {
                InventoryScreen(
                    entries = listOf(leftover),
                    categories = categories,
                    prefs = UserPrefs(),
                    today = today,
                    onOpenItem = {},
                    onAddItem = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // The row is one spoken sentence for TalkBack; the second line is a
        // visible Text inside it, so look at the unmerged tree.
        compose.onNodeWithText("Leftover pasta", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Leftover", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("FRIDGE", useUnmergedTree = true).assertExists()
        // The place is on the group label, so the row must not repeat it.
        compose.onAllNodesWithText("Fridge \u00b7 Leftover", useUnmergedTree = true)
            .assertCountEquals(0)
        compose.onNodeWithContentDescription("Leftover pasta, Leftover", substring = true).assertExists()
        capture("inventory-leftover-row.png")
    }

    @Composable
    private fun Shell(
        route: Route,
        theme: AppTheme,
        content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
    ) {
        PantryLoopTheme(theme = theme) {
            PantryScaffold(
                current = route,
                onNavigate = {},
                snackbarHostState = SnackbarHostState(),
                consumeTopInset = route !is Route.Inventory,
                content = content,
            )
        }
    }

    @Test
    fun shellInventoryLight() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    InventoryScreen(
                        entries = entries,
                        categories = categories,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-inventory-light.png")
    }

    @Test
    fun shellInventoryDark() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.DARK) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    InventoryScreen(
                        entries = entries,
                        categories = categories,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-inventory-dark.png")
    }

    /**
     * Status is never carried by colour alone: every status a row can show has a
     * glyph as well (design-system.md, accessibility.md). Eggs is out, Milk and
     * Tomato paste are expired, Yoghurt and Spinach are expiring.
     */
    @Test
    fun everyStatusCarriesAGlyphNotJustColour() {
        compose.setContent {
            PantryLoopTheme {
                InventoryScreen(
                    entries = entries,
                    categories = categories,
                    prefs = UserPrefs(),
                    today = today,
                    onOpenItem = {},
                    onAddItem = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        compose.onAllNodesWithContentDescription("Out", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Expired", useUnmergedTree = true).assertCountEquals(2)
        assertTrue(
            compose.onAllNodesWithContentDescription("Expiring soon", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        capture("inventory-status-glyphs.png")
    }

    private fun shellDetail(theme: AppTheme, name: String) {
        compose.setContent {
            Shell(Route.Details("lot-1"), theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ItemDetailsScreen(
                        // 1 L bought, 0.5 L used, so the header has to read 0.5 L.
                        entry = entries.first().copy(quantity = 0.5),
                        movements = listOf(
                            MovementRecord("m1", "lot-1", MovementKind.PURCHASE, 1.0, MeasureUnit.LITER, null, null, note = null, occurredAt = at(today.minusDays(1), 18)),
                            MovementRecord("m2", "lot-1", MovementKind.CONSUME, -0.5, MeasureUnit.LITER, null, null, note = null, occurredAt = at(today, 8)),
                        ),
                        prefs = UserPrefs(),
                        today = today,
                        locations = locations,
                        onBack = {},
                        onEdit = {},
                        onUsedUp = {},
                        onConsumeOne = {},
                        onDelete = {},
                        onAddToShopping = {},
                        onSetState = {},
                        onMove = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture(name)
    }

    @Test
    fun shellItemDetailsLight() = shellDetail(AppTheme.LIGHT, "shell-details-light.png")

    @Test
    fun shellItemDetailsDark() = shellDetail(AppTheme.DARK, "shell-details-dark.png")

    private fun shellDetailAt2x(theme: AppTheme, name: String) {
        compose.setContent {
            Shell(Route.Details("lot-1"), theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    val base = LocalDensity.current
                    CompositionLocalProvider(
                        LocalDensity provides Density(base.density, 2.0f),
                    ) {
                        ItemDetailsScreen(
                            entry = entries.first(),
                            movements = emptyList(),
                            prefs = UserPrefs(),
                            today = today,
                            locations = locations,
                            onBack = {},
                            onEdit = {},
                            onUsedUp = {},
                            onConsumeOne = {},
                            onDelete = {},
                            onAddToShopping = {},
                            onSetState = {},
                            onMove = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        capture(name)
    }

    @Test
    fun shellItemDetailsLightAt2x() = shellDetailAt2x(AppTheme.LIGHT, "shell-details-light-2x.png")

    @Test
    fun shellItemDetailsDarkAt2x() = shellDetailAt2x(AppTheme.DARK, "shell-details-dark-2x.png")

    private fun shellSettings(theme: AppTheme, name: String) {
        compose.setContent {
            Shell(Route.Settings, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    SettingsScreen(
                        prefs = UserPrefs(),
                        onBack = {},
                        onLanguage = {},
                        onTheme = {},
                        onWindowDays = {},
                        onReminders = {},
                        exportJson = { _, _ -> },
                        restoreJson = { _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture(name)
    }

    @Test
    fun shellSettingsLight() = shellSettings(AppTheme.LIGHT, "shell-settings-light.png")

    @Test
    fun shellSettingsDark() = shellSettings(AppTheme.DARK, "shell-settings-dark.png")

    private fun shellAddEdit(theme: AppTheme, name: String) {
        compose.setContent {
            Shell(Route.Add, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    AddEditScreen(
                        editing = null,
                        initialName = "",
                        barcode = null,
                        locations = locations,
                        categories = categories,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture(name)
    }

    @Test
    fun shellAddEditLight() = shellAddEdit(AppTheme.LIGHT, "shell-addedit-light.png")

    @Test
    fun shellAddEditDark() = shellAddEdit(AppTheme.DARK, "shell-addedit-dark.png")

    /**
     * The status marker must survive the 2.0 reflow: at large font the row stacks
     * the name above the columns, and the glyph has to come with it, or status is
     * carried by colour alone.
     */
    @Test
    fun statusGlyphsSurviveTheLargeFontReflow() {
        compose.setContent {
            PantryLoopTheme {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, 2.0f),
                ) {
                    InventoryScreen(
                        entries = entries,
                        categories = categories,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        compose.onAllNodesWithContentDescription("Out", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Expired", useUnmergedTree = true).assertCountEquals(2)
        assertTrue(
            compose.onAllNodesWithContentDescription("Expiring soon", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        capture("inventory-status-glyphs-2x.png")
    }

    /**
     * The proof that the capsule blurs rather than only tints: content is placed
     * deliberately behind it. Whatever sits under the pill must be unreadable while
     * the same content outside the pill stays sharp.
     */
    @Test
    fun glassBlurProof() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .padding(padding)
                        .fillMaxSize(),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "Sharp above the capsule",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(16.dp),
                        )
                        Spacer(Modifier.weight(1f))
                        // Deliberately inside the capsule's band, so whatever sits
                        // here is the content the pill is drawing over.
                        Text(
                            text = "Milk  1 L  21 Dec",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 16.dp, bottom = 34.dp),
                        )
                    }
                }
            }
        }
        capture("glass-blur-proof.png")
    }

    /**
     * The alpha probe: the capsule over one known solid colour. Sampling a pixel
     * inside it gives the effective alpha actually drawn.
     */
    @Test
    fun glassAlphaProbe() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color(0xFF0000FF)),
                )
            }
        }
        capture("glass-alpha-probe.png")
    }

    /**
     * Does this harness render a blur at all? Two identical frames, one blurred.
     * If the pixels match, the JVM harness cannot show blur and no render can
     * prove the capsule's glass; that has to be said rather than implied.
     */
    @Test
    fun blurCapabilityProbe() {
        compose.setContent {
            PantryLoopTheme {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(Color.White),
                    ) {
                        Text(
                            text = "Milk 1 L",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.Black,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(Color.White),
                    ) {
                        Text(
                            text = "Milk 1 L",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.Black,
                            modifier = Modifier
                                .padding(8.dp)
                                .blur(6.dp),
                        )
                    }
                }
            }
        }
        capture("blur-capability-probe.png")
    }

    private fun arabicShell(theme: AppTheme, scale: Float, name: String, content: @Composable () -> Unit) {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                Shell(Route.Inventory, theme) { padding ->
                    androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                        val base = LocalDensity.current
                        CompositionLocalProvider(
                            LocalDensity provides Density(base.density, scale),
                            androidx.compose.ui.platform.LocalLayoutDirection provides
                                androidx.compose.ui.unit.LayoutDirection.Rtl,
                        ) {
                            content()
                        }
                    }
                }
            }
        }
        capture(name)
    }

    @Composable
    private fun arabicInventory() {
        InventoryScreen(
            entries = arabicEntries,
            categories = categories,
            prefs = UserPrefs(language = AppLanguage.ARABIC),
            today = today,
            onOpenItem = {},
            onAddItem = {},
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Test
    fun shellInventoryArabic() = arabicShell(AppTheme.LIGHT, 1f, "shell-inventory-ar.png") { arabicInventory() }

    @Test
    fun shellInventoryArabic2x() = arabicShell(AppTheme.LIGHT, 2f, "shell-inventory-ar-2x.png") { arabicInventory() }

    @Test
    fun shellInventoryArabicDark() = arabicShell(AppTheme.DARK, 1f, "shell-inventory-ar-dark.png") { arabicInventory() }

    @Test
    fun shellDetailsArabic() = arabicShell(AppTheme.LIGHT, 1f, "shell-details-ar.png") {
        ItemDetailsScreen(
            entry = arabicEntries.first(),
            movements = emptyList(),
            prefs = UserPrefs(language = AppLanguage.ARABIC),
            today = today,
            locations = locations,
            onBack = {},
            onEdit = {},
            onUsedUp = {},
            onConsumeOne = {},
            onDelete = {},
            onAddToShopping = {},
            onSetState = {},
            onMove = {},
            modifier = Modifier.fillMaxSize(),
        )
    }

    @Test
    fun dialogsArabic() {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                PantryLoopTheme(theme = AppTheme.LIGHT) {
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) {
                        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Color(0xFFF2F2F7))) {
                            IosAlertCard(
                                title = stringResource(R.string.details_delete_confirm),
                                message = stringResource(R.string.details_delete_confirm_body, "حليب"),
                                confirmLabel = stringResource(R.string.action_delete),
                                onConfirm = {},
                                dismissLabel = stringResource(R.string.action_cancel),
                                onDismiss = {},
                                destructive = true,
                            )
                        }
                    }
                }
            }
        }
        capture("dialogs-ar.png")
    }

    private fun rowLayoutHeight(entry: InventoryEntry, lang: AppLanguage, locale: java.util.Locale): Int {
        compose.setContent {
            ProvideAppLanguage(lang) {
                PantryLoopTheme {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                        StockLedgerRow(
                            entry = entry,
                            today = today,
                            windowDays = UserPrefs().windowDays,
                            locale = locale,
                            onClick = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val node = compose.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().first()
        return node.size.height
    }

    /** The resolved type style inside the composition, per language. */
    @Test
    fun resolvedBodyMedium() {
        val out = StringBuilder()
        fun capture(lang: AppLanguage, tag: String) {
            compose.setContent {
                ProvideAppLanguage(lang) {
                    PantryLoopTheme {
                        val style = MaterialTheme.typography.bodyMedium
                        out.append(
                            "$tag fontSize=${style.fontSize.value} lineHeight=${style.lineHeight.value} " +
                                "family=${style.fontFamily} trim=${style.lineHeightStyle}\n",
                        )
                        Text("test", style = style)
                    }
                }
            }
            compose.waitForIdle()
        }
        capture(AppLanguage.ENGLISH, "en")
        java.io.File("/tmp/typography.txt").writeText(out.toString())
    }

    @Test
    fun resolvedBodyMediumArabic() {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                PantryLoopTheme {
                    val style = MaterialTheme.typography.bodyMedium
                    java.io.File("/tmp/typography.txt").appendText(
                        "ar fontSize=${style.fontSize.value} lineHeight=${style.lineHeight.value} " +
                            "family=${style.fontFamily} trim=${style.lineHeightStyle}\n",
                    )
                    Text("اختبار", style = style)
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun rowLayoutEnglish() {
        val h = rowLayoutHeight(entries.first(), AppLanguage.ENGLISH, java.util.Locale("en"))
        java.io.File("/tmp/rowlayout.txt").writeText("en=$h\n")
    }

    @Test
    fun rowLayoutArabic() {
        val h = rowLayoutHeight(arabicEntries.first(), AppLanguage.ARABIC, java.util.Locale("ar"))
        java.io.File("/tmp/rowlayout.txt").appendText("ar=$h\n")
    }

    /** One ledger row on its own, per language, so its height can be measured. */
    @Test
    fun rowHeightEnglish() {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ENGLISH) {
                PantryLoopTheme {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                        StockLedgerRow(
                            entry = entries.first(),
                            today = today,
                            windowDays = UserPrefs().windowDays,
                            locale = java.util.Locale("en"),
                            onClick = {},
                        )
                    }
                }
            }
        }
        capture("row-en.png")
    }

    @Test
    fun rowHeightArabic() {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                PantryLoopTheme {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                        StockLedgerRow(
                            entry = arabicEntries.first(),
                            today = today,
                            windowDays = UserPrefs().windowDays,
                            locale = java.util.Locale("ar"),
                            onClick = {},
                        )
                    }
                }
            }
        }
        capture("row-ar.png")
    }

    private fun emptyState(theme: AppTheme, name: String) {
        compose.setContent {
            Shell(Route.Inventory, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    InventoryScreen(
                        entries = emptyList(),
                        categories = categories,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture(name)
    }

    @Test
    fun emptyStateLight() = emptyState(AppTheme.LIGHT, "empty-inventory-light.png")

    @Test
    fun emptyStateDark() = emptyState(AppTheme.DARK, "empty-inventory-dark.png")

    private fun actionSheet(theme: AppTheme, name: String, rtl: Boolean = false) {
        compose.setContent {
            ProvideAppLanguage(if (rtl) AppLanguage.ARABIC else AppLanguage.ENGLISH) {
                PantryLoopTheme(theme = theme) {
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            if (rtl) androidx.compose.ui.unit.LayoutDirection.Rtl
                            else androidx.compose.ui.unit.LayoutDirection.Ltr,
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier
                                .fillMaxSize()
                                .background(if (theme == AppTheme.DARK) Color.Black else Color(0xFFF2F2F7))
                                .padding(horizontal = 8.dp, vertical = 24.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            IosActionSheetCard(
                                title = stringResource(R.string.details_move),
                                options = listOf(
                                    stringResource(R.string.location_pantry) to {},
                                    stringResource(R.string.location_fridge) to {},
                                    stringResource(R.string.location_freezer) to {},
                                ),
                                cancelLabel = stringResource(R.string.action_cancel),
                                onCancel = {},
                            )
                        }
                    }
                }
            }
        }
        capture(name)
    }

    @Test
    fun actionSheetLight() = actionSheet(AppTheme.LIGHT, "action-sheet-light.png")

    @Test
    fun actionSheetDark() = actionSheet(AppTheme.DARK, "action-sheet-dark.png")

    @Test
    fun actionSheetArabic() = actionSheet(AppTheme.LIGHT, "action-sheet-ar.png", rtl = true)

    /**
     * The launcher mark, composed the way the launcher composes it: background
     * colour plus the 108dp foreground layer, then masked. The adaptive-icon XML
     * itself is a Drawable, which Compose cannot paint, so the layers are stacked
     * here by hand.
     */
    @Test
    fun appIcon() {
        compose.setContent {
            Column(
                modifier = Modifier.fillMaxSize().background(Color(0xFFF2F2F7)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    IconMark(48.dp, CircleShape)
                    IconMark(110.dp, CircleShape)
                    IconMark(110.dp, RoundedCornerShape(26.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    IconMark(110.dp, androidx.compose.ui.graphics.RectangleShape)
                    IconMark(110.dp, RoundedCornerShape(26.dp), mono = true)
                    IconMark(110.dp, CircleShape, mono = true)
                }
            }
        }
        capture("app-icon.png")
    }

    /**
     * One launcher icon. The launcher paints the whole 108dp layer and then masks
     * it, so nothing is rescaled here; the artwork sits inside the 72dp safe zone
     * and survives every mask. [mono] swaps in the themed-icon silhouette.
     */
    @Composable
    private fun IconMark(size: Dp, shape: Shape, mono: Boolean = false) {
        Box(
            modifier = Modifier.size(size).clip(shape).background(if (mono) Color(0xFF3A3A3C) else Color(0xFFFBF7F1)),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(
                    if (mono) R.drawable.ic_launcher_monochrome else R.drawable.ic_launcher_foreground,
                ),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                colorFilter = if (mono) androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFE5E5EA)) else null,
            )
        }
    }

    private fun shellInventoryAt(theme: AppTheme, scale: Float, name: String) {
        compose.setContent {
            Shell(Route.Inventory, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    val base = LocalDensity.current
                    CompositionLocalProvider(
                        LocalDensity provides Density(base.density, scale),
                    ) {
                        InventoryScreen(
                            entries = entries,
                            categories = categories,
                            prefs = UserPrefs(),
                            today = today,
                            onOpenItem = {},
                            onAddItem = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        capture(name)
    }

    @Test
    fun shellInventoryLightAt2x() = shellInventoryAt(AppTheme.LIGHT, 2.0f, "shell-inventory-light-2x.png")

    @Test
    fun shellInventoryDarkAt2x() = shellInventoryAt(AppTheme.DARK, 2.0f, "shell-inventory-dark-2x.png")

    @Test
    fun shellShoppingDark() {
        compose.setContent {
            Shell(Route.Shopping, AppTheme.DARK) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ShoppingScreen(
                        items = shopping,
                        needs = emptyList(),
                        onAdd = {},
                        onToggle = {},
                        onRemove = {},
                        onAddNeed = {},
                        onAddAllNeeds = {},
                        onConvert = {},
                        onClearChecked = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-shopping-dark.png")
    }

    @Test
    fun shellShoppingLight() {
        compose.setContent {
            Shell(Route.Shopping, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ShoppingScreen(
                        items = shopping,
                        needs = emptyList(),
                        onAdd = {},
                        onToggle = {},
                        onRemove = {},
                        onAddNeed = {},
                        onAddAllNeeds = {},
                        onConvert = {},
                        onClearChecked = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-shopping-light.png")
    }

    @Test
    fun shellHomeLight() {
        compose.setContent {
            Shell(Route.Home, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    HomeScreen(
                        entries = entries,
                        needs = emptyList(),
                        shoppingItems = shopping,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        onOpenInventory = {},
                        onOpenShopping = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-home-light.png")
    }

    @Test
    fun shellHomeDark() {
        compose.setContent {
            Shell(Route.Home, AppTheme.DARK) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    HomeScreen(
                        entries = entries,
                        needs = emptyList(),
                        shoppingItems = shopping,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        onOpenInventory = {},
                        onOpenShopping = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-home-dark.png")
    }
}
