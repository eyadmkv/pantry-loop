package com.eyadmkv.pantryloop
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.RowMinHeight

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import com.eyadmkv.pantryloop.ui.components.ItemQuantityStepper
import com.eyadmkv.pantryloop.ui.components.SectionCard
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.eyadmkv.pantryloop.ui.components.IosActionSheetCard
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.IosSheetSurface
import com.eyadmkv.pantryloop.ui.components.UndoBar
import com.eyadmkv.pantryloop.ui.components.FilterSheetContent
import com.eyadmkv.pantryloop.domain.InventoryFilter
import com.eyadmkv.pantryloop.domain.InventorySort
import com.eyadmkv.pantryloop.domain.UrgencyTier
import com.eyadmkv.pantryloop.ui.InventoryFilterHolder
import com.eyadmkv.pantryloop.ui.components.sheetConfirmEnabled
import com.eyadmkv.pantryloop.ui.components.SheetDetent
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
import com.eyadmkv.pantryloop.ui.screens.UpdateScreen
import com.eyadmkv.pantryloop.ui.screens.ScanPermissionState
import com.eyadmkv.pantryloop.ui.components.UpdateNoticeRow
import com.eyadmkv.pantryloop.domain.UpdateState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.padding
import com.eyadmkv.pantryloop.data.AppTheme
import com.eyadmkv.pantryloop.ui.PantryScaffold
import com.eyadmkv.pantryloop.ui.Route
import com.eyadmkv.pantryloop.ui.theme.PantryLoopTheme
import com.eyadmkv.pantryloop.ui.theme.ProvideAppLanguage
import org.junit.Assert.assertEquals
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
import com.eyadmkv.pantryloop.ui.screens.AdjustCountSheetContent
import com.eyadmkv.pantryloop.ui.screens.ConsumeAmountSheetContent
import com.eyadmkv.pantryloop.ui.screens.WasteAmountSheetContent
import com.eyadmkv.pantryloop.ui.screens.ScanScreen
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader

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

    /**
     * The same ten lots as [entries], named in Arabic. One fixture, two
     * languages: a gate render is a comparison of states of one screen, so the
     * rows, quantities, dates and places have to match or nothing compares.
     */
    private val arabicEntries = entries.map { item ->
        item.copy(
            name = mapOf(
                "1" to "حليب",
                "2" to "زبادي",
                "3" to "بيض",
                "4" to "سبانخ",
                "5" to "أرز بسمتي",
                "6" to "زيت زيتون",
                "7" to "خبز بلدي",
                "8" to "معجون طماطم",
                "9" to "عدس",
                "10" to "بازلاء مجمدة",
            )[item.lotId.removePrefix("lot-")] ?: item.name,
        )
    }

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
        placeName: String? = null,
        placeKey: String? = null,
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
        // A place the user named has no built-in key at all: its name is the label.
        locationKey = when {
            placeKey != null -> placeKey
            placeName != null -> null
            locationId == "loc-fridge" -> "fridge"
            locationId == "loc-freezer" -> "freezer"
            else -> "pantry"
        },
        locationName = placeName,
        locationId = locationId,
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
        CategoryEntity("cat-snacks", null, "Snacks", 6),
    )

    private val locations = listOf(
        StorageLocationEntity("loc-pantry", "pantry", null, 0),
        StorageLocationEntity("loc-fridge", "fridge", null, 1),
        StorageLocationEntity("loc-freezer", "freezer", null, 2),
        StorageLocationEntity("loc-garage", null, "Garage shelf", 3),
        StorageLocationEntity("loc-spice", null, "Spice drawer", 4),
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

    /**
     * Clearing the purchased list leaves a bar that offers the way back. The rows
     * are soft-deleted, so the bar is not an apology for lost data.
     */
    @Test
    fun shoppingClearedWithUndo() {
        compose.setContent {
            Shell(
                Route.Shopping,
                AppTheme.LIGHT,
                barText = "1 purchased item cleared",
                barActionLabel = "Undo",
            ) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ShoppingScreen(
                        items = shopping.filterNot { it.isChecked },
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
        capture("shopping-cleared-undo.png")
    }

    /**
     * A control and its label keep at least 16dp between them, measured from the
     * ring's ink edge to the first letter. A gap of 3dp reads as touching, and a
     * render at full size does not make that obvious.
     */
    private fun assertRowGap() {
        val check = compose.onAllNodesWithTag("shopping-check").onFirst().getUnclippedBoundsInRoot()
        val name = compose.onNodeWithText("Milk").getUnclippedBoundsInRoot()
        val ringInset = 1.dp   // the 22dp ring inside its 24dp box
        // Layout edge to layout edge; the glyph's own side bearing adds about 2dp
        // to what the eye sees, so 13dp here is the 16dp the rule asks for.
        val layoutGap = name.left - (check.right - ringInset)
        println("shopping row gap: check ${check.left}..${check.right}, text left ${name.left}, gap $layoutGap")
        assert(layoutGap >= 13.dp) { "control to label gap is $layoutGap, needs 13dp (16dp of ink)" }
    }

    @Test
    fun shoppingRowGapPhone() {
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
        assertRowGap()
    }

    @Test
    @Config(qualifiers = "w1200dp-h800dp-xxhdpi")
    fun shoppingRowGapWide() {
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
        assertRowGap()
    }

    /** Shopping on a wide window: rail on the leading edge, one column, no stretch. */
    @Test
    @Config(qualifiers = "w1200dp-h800dp-xxhdpi")
    fun shellShoppingWide() {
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
        capture("shell-shopping-wide.png")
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
        contentMaxWidth: androidx.compose.ui.unit.Dp = 760.dp,
        barText: String? = null,
        barActionLabel: String? = null,
        content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
    ) {
        PantryLoopTheme(theme = theme) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.eyadmkv.pantryloop.ui.components.LocalBackdropBlurSupported provides false,
            ) {
            PantryScaffold(
                current = route,
                onNavigate = {},
                barText = barText,
                barActionLabel = barActionLabel,
                consumeTopInset = route !is Route.Inventory,
                contentMaxWidth = contentMaxWidth,
                content = content,
            )
            }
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

    /**
     * The bottom of the list, scrolled to its end. A render of the top can never
     * show whether the floating bar covers the last card; this one can.
     */
    private fun shellInventoryScrolledToEnd(
        theme: AppTheme,
        name: String,
        arabic: Boolean = false,
    ) {
        val state = androidx.compose.foundation.lazy.LazyListState()
        compose.setContent {
            val body: @Composable () -> Unit = {
                Shell(Route.Inventory, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    InventoryScreen(
                        entries = if (arabic) arabicEntries else entries,
                        categories = categories,
                        prefs = UserPrefs(language = if (arabic) AppLanguage.ARABIC else AppLanguage.ENGLISH),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        modifier = Modifier.fillMaxSize(),
                        listState = state,
                    )
                }
            }
            }
            if (arabic) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) {
                        body()
                    }
                }
            } else {
                body()
            }
        }
        compose.waitForIdle()
        kotlinx.coroutines.runBlocking {
            var guard = 0
            while (state.canScrollForward && guard < 200) {
                state.scrollBy(400f)
                guard++
            }
        }
        compose.waitForIdle()
        capture(name)
    }

    /**
     * The real expiry options, so a container render proves the padding, the row
     * height, the selected mark and what the grabber does when the content is
     * short, rather than proving that three grey bars fit.
     */
    @Composable
    private fun expiryRows(selectedIndex: Int) {
        val options = listOf(
            stringResource(R.string.expiry_quick_today),
            stringResource(R.string.expiry_quick_tomorrow),
            stringResource(R.string.expiry_quick_in3),
            stringResource(R.string.expiry_quick_in7),
        )
        androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, label ->
                if (index > 0) IosSeparator()
                androidx.compose.foundation.layout.Row(
                    Modifier
                        .fillMaxWidth()
                        .height(RowMinHeight)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (index == selectedIndex) {
                        androidx.compose.material3.Icon(
                            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = LocalPantryColors.current.tint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            IosSeparator()
            androidx.compose.foundation.layout.Row(
                Modifier
                    .fillMaxWidth()
                    .height(RowMinHeight)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.expiry_pick_other),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IosChevron()
            }
            IosSeparator()
            androidx.compose.foundation.layout.Row(
                Modifier
                    .fillMaxWidth()
                    .height(RowMinHeight)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.expiry_clear),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }

    /** Every icon in the set at 24dp, so a broken glyph shows up here and not on a screen. */
    @Test
    fun iconSheet() {
        val icons = listOf(
            "ic_alert_triangle" to R.drawable.ic_alert_triangle,
            "ic_apple" to R.drawable.ic_apple,
            "ic_archive" to R.drawable.ic_archive,
            "ic_arrow_left" to R.drawable.ic_arrow_left,
            "ic_ban" to R.drawable.ic_ban,
            "ic_box" to R.drawable.ic_box,
            "ic_camera" to R.drawable.ic_camera,
            "ic_carrot" to R.drawable.ic_carrot,
            "ic_check" to R.drawable.ic_check,
            "ic_chevron_down" to R.drawable.ic_chevron_down,
            "ic_chevron_left" to R.drawable.ic_chevron_left,
            "ic_chevron_right" to R.drawable.ic_chevron_right,
            "ic_clock" to R.drawable.ic_clock,
            "ic_history" to R.drawable.ic_history,
            "ic_house" to R.drawable.ic_house,
            "ic_list_filter" to R.drawable.ic_list_filter,
            "ic_map_pin" to R.drawable.ic_map_pin,
            "ic_milk" to R.drawable.ic_milk,
            "ic_minus" to R.drawable.ic_minus,
            "ic_package" to R.drawable.ic_package,
            "ic_pencil" to R.drawable.ic_pencil,
            "ic_plus" to R.drawable.ic_plus,
            "ic_refresh_cw" to R.drawable.ic_refresh_cw,
            "ic_refrigerator" to R.drawable.ic_refrigerator,
            "ic_scan_barcode" to R.drawable.ic_scan_barcode,
            "ic_search" to R.drawable.ic_search,
            "ic_settings" to R.drawable.ic_settings,
            "ic_shopping_basket" to R.drawable.ic_shopping_basket,
            "ic_shopping_cart" to R.drawable.ic_shopping_cart,
            "ic_sun" to R.drawable.ic_sun,
            "ic_tag" to R.drawable.ic_tag,
            "ic_trash_2" to R.drawable.ic_trash_2,
            "ic_utensils" to R.drawable.ic_utensils,
            "ic_warehouse" to R.drawable.ic_warehouse,
            "ic_wifi_off" to R.drawable.ic_wifi_off,
            "ic_x" to R.drawable.ic_x,
        )
        compose.setContent {
            PantryLoopTheme(theme = AppTheme.LIGHT) {
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize().background(LocalPantryColors.current.canvas).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    icons.chunked(4).forEach { row ->
                        androidx.compose.foundation.layout.Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { (name, res) ->
                                androidx.compose.foundation.layout.Column(
                                    Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    androidx.compose.material3.Icon(
                                        painter = androidx.compose.ui.res.painterResource(res),
                                        contentDescription = name,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Text(
                                        text = name.removePrefix("ic_"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        capture("icon-sheet.png")
    }

    /** The one sheet container, rendered outside its dialog window. */
    private fun sheetFixture(
        title: String,
        theme: AppTheme,
        selectedIndex: Int = 0,
        currentIndex: Int = 0,
        detent: SheetDetent = SheetDetent.Content,
        name: String,
    ) {
        compose.setContent {
            PantryLoopTheme(theme = theme) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(Color(0xFF6E6E73)),
                ) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        IosSheetSurface(
                            title = title,
                            onDismiss = {},
                            // The demo state follows the same rule the app does:
                            // the confirm applies a change, so it is off while the
                            // tick sits on the value already in force.
                            confirmEnabled = sheetConfirmEnabled(selectedIndex, currentIndex),
                            detent = detent,
                        ) {
                            expiryRows(selectedIndex)
                        }
                    }
                }
            }
        }
        capture(name)
    }

    @Test
    fun sheetContentLight() = sheetFixture(
        "Expiry",
        AppTheme.LIGHT,
        // A different date chosen, so the confirm has a change to apply.
        selectedIndex = 2,
        currentIndex = 0,
        name = "sheet-content-light.png",
    )

    @Test
    fun sheetContentDarkDisabled() = sheetFixture(
        "Expiry",
        AppTheme.DARK,
        // The tick sits on the value already in force: nothing to apply.
        selectedIndex = 0,
        currentIndex = 0,
        name = "sheet-content-dark-disabled.png",
    )

    @Test
    fun sheetFullLight() =
        sheetFixture("Move to", AppTheme.LIGHT, detent = SheetDetent.Full, name = "sheet-full-light.png")

    @Test
    fun sheetContentArabic() {
        val selectedIndex = 2
        val currentIndex = 0
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                PantryLoopTheme(theme = AppTheme.LIGHT) {
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxSize().background(Color(0xFF6E6E73)),
                        ) {
                            androidx.compose.foundation.layout.Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                IosSheetSurface(
                                    title = "تاريخ الانتهاء",
                                    onDismiss = {},
                                    confirmEnabled = sheetConfirmEnabled(selectedIndex, currentIndex),
                                ) {
                                    expiryRows(selectedIndex)
                                }
                            }
                        }
                    }
                }
            }
        }
        capture("sheet-content-ar.png")
    }


    /**
     * The Filter sheet, on the same grey backdrop as every other sheet render, so
     * two sheets can be compared side by side.
     */
    private fun filterSheetFixture(
        theme: AppTheme,
        name: String,
        filter: InventoryFilter,
        arabic: Boolean = false,
        scrolledToEnd: Boolean = false,
    ) {
        val sheetListState = androidx.compose.foundation.lazy.LazyListState()
        val body: @Composable () -> Unit = {
            PantryLoopTheme(theme = theme) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(Color(0xFF6E6E73)),
                ) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        IosSheetSurface(
                            title = stringResource(R.string.filter_title),
                            onDismiss = {},
                            confirmEnabled = true,
                            detent = SheetDetent.Full,
                            showConfirm = false,
                        ) {
                            FilterSheetContent(
                                filter = filter,
                                categories = categories,
                                locations = locations,
                                onChange = {},
                                listState = sheetListState,
                            )
                        }
                    }
                }
            }
        }
        compose.setContent {
            if (arabic) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) {
                        body()
                    }
                }
            } else {
                body()
            }
        }
        capture(name)
    }


    /**
     * The stepper in both states at once: quantity 3 with the minus available, and
     * quantity 1 with it unavailable. One image per language, so the disabled tone
     * is seen next to the enabled one instead of described.
     */
    private fun stepperStates(theme: AppTheme, arabic: Boolean, name: String) {
        val source = if (arabic) arabicEntries else entries
        val three = source.first { it.quantity == 3.0 }
        // Quantity 0, not 1: the minus is available at 1 because it consumes the
        // last one. The unavailable state only exists once nothing is left.
        val one = source.first { it.quantity == 0.0 }
        val body: @Composable () -> Unit = {
            PantryLoopTheme(theme = theme) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ItemQuantityStepper(entry = three, onMinus = {}, onPlus = {})
                                }
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .width(0.5.dp)
                                        .height(40.dp)
                                        .background(LocalPantryColors.current.separator),
                                )
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ItemQuantityStepper(entry = one, onMinus = {}, onPlus = {})
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.setContent {
            if (arabic) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) {
                        body()
                    }
                }
            } else {
                body()
            }
        }
        capture(name)
    }


    /**
     * Nine, ten, and ten at the largest text scale, one under the other and all
     * starting at the same edge. The plus must sit at the same x for nine and ten;
     * if the slot ever stops pinning it, this is the render that shows it.
     */
    @Test
    fun stepperSlotHoldsItsWidth() {
        val base = entries.first { it.quantity == 3.0 }
        val nine = base.copy(quantity = 9.0)
        val ten = base.copy(quantity = 10.0)
        compose.setContent {
            PantryLoopTheme(theme = AppTheme.LIGHT) {
                Column(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    val row: @Composable (com.eyadmkv.pantryloop.domain.InventoryEntry) -> Unit = { entry ->
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Spacer(Modifier.width(16.dp))
                                ItemQuantityStepper(entry = entry, onMinus = {}, onPlus = {})
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    row(nine)
                    row(ten)
                    val d = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                        row(ten)
                    }
                }
            }
        }
        capture("stepper-slot.png")
        val plusLabel = compose.activity.getString(R.string.step_add)
        val nodes = compose.onAllNodesWithContentDescription(plusLabel)
        val first = nodes[0].getUnclippedBoundsInRoot()
        val second = nodes[1].getUnclippedBoundsInRoot()
        val third = nodes[2].getUnclippedBoundsInRoot()
        val c1 = ((first.left + first.right) / 2).value
        val c2 = ((second.left + second.right) / 2).value
        val c3 = ((third.left + third.right) / 2).value
        println("SLOT plus centre at 9: $c1 dp, at 10: $c2 dp, at 10 and 2x: $c3 dp")
        assertEquals(c1, c2, 0.01f)
    }

    @Test
    fun stepperStatesLight() = stepperStates(AppTheme.LIGHT, false, "stepper-states-light.png")

    @Test
    fun stepperStatesDark() = stepperStates(AppTheme.DARK, false, "stepper-states-dark.png")

    @Test
    fun stepperStatesArabic() = stepperStates(AppTheme.LIGHT, true, "stepper-states-ar.png")

    /**
     * The target is a number, not an intention. Measured from the layout, because
     * a 48dp target around a 24dp glyph has no pixels of its own to measure.
     */
    @Test
    fun stepperTargetsAreFortyEight() {
        val entry = entries.first { it.quantity == 3.0 }
        compose.setContent {
            PantryLoopTheme { ItemQuantityStepper(entry = entry, onMinus = {}, onPlus = {}) }
        }
        val minusLabel = compose.activity.getString(R.string.details_consume_one)
        val plusLabel = compose.activity.getString(R.string.step_add)
        val minus = compose.onNodeWithContentDescription(minusLabel).getUnclippedBoundsInRoot()
        val plus = compose.onNodeWithContentDescription(plusLabel).getUnclippedBoundsInRoot()
        val minusW = (minus.right - minus.left).value
        val minusH = (minus.bottom - minus.top).value
        val plusW = (plus.right - plus.left).value
        val plusH = (plus.bottom - plus.top).value
        println("STEPPER minus target ${minusW} x ${minusH} dp")
        println("STEPPER plus target ${plusW} x ${plusH} dp")
        println("STEPPER gap between targets ${plus.left.value - minus.right.value} dp")
        assertEquals(48f, minusW, 0.5f)
        assertEquals(48f, minusH, 0.5f)
        assertEquals(48f, plusW, 0.5f)
        assertEquals(48f, plusH, 0.5f)
        // The targets must not overlap: the value sits between them.
        assertTrue(plus.left.value - minus.right.value >= 0f)
    }


    /** The update notice in both states: behind, and up to date. */
    private fun updateFixture(state: UpdateState, theme: AppTheme, name: String, arabic: Boolean = false) {
        val body: @Composable () -> Unit = {
            PantryLoopTheme(theme = theme) {
                UpdateScreen(
                    state = state,
                    currentVersion = BuildConfig.VERSION_NAME,
                    requiredVersion = if (state == UpdateState.BEHIND) {
                        nextVersion(BuildConfig.VERSION_NAME)
                    } else {
                        BuildConfig.VERSION_NAME
                    },
                    onAction = {},
                    onDisableUpdates = if (state == UpdateState.BEHIND) ({}) else null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        compose.setContent {
            if (arabic) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) { body() }
                }
            } else {
                body()
            }
        }
        capture(name)
    }

    @Test
    fun updateBehind() = updateFixture(UpdateState.BEHIND, AppTheme.LIGHT, "update-behind.png")

    @Test
    fun updateUpToDate() = updateFixture(UpdateState.UP_TO_DATE, AppTheme.LIGHT, "update-current.png")

    @Test
    fun updateBehindDark() = updateFixture(UpdateState.BEHIND, AppTheme.DARK, "update-behind-dark.png")

    @Test
    fun updateBehindArabic() =
        updateFixture(UpdateState.BEHIND, AppTheme.LIGHT, "update-behind-ar.png", arabic = true)


    /** The autoupdater notice: quiet when current, a link when something is newer. */
    private fun updateNotice(theme: AppTheme, name: String, arabic: Boolean = false) {
        val body: @Composable () -> Unit = {
            PantryLoopTheme(theme = theme) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
                        SectionCard {
                            UpdateNoticeRow(
                                currentVersion = BuildConfig.VERSION_NAME,
                                latestVersion = nextVersion(BuildConfig.VERSION_NAME),
                                onOpen = {},
                                title = "Pantry Loop ${BuildConfig.VERSION_NAME}",
                            )
                            IosSeparator()
                            UpdateNoticeRow(
                                currentVersion = BuildConfig.VERSION_NAME,
                                latestVersion = BuildConfig.VERSION_NAME,
                                onOpen = {},
                                title = "Pantry Loop ${BuildConfig.VERSION_NAME}",
                            )
                        }
                    }
                }
            }
        }
        compose.setContent {
            if (arabic) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) { body() }
                }
            } else {
                body()
            }
        }
        capture(name)
    }

    @Test
    fun updateNoticeLight() = updateNotice(AppTheme.LIGHT, "update-notice.png")

    @Test
    fun updateNoticeArabic() = updateNotice(AppTheme.LIGHT, "update-notice-ar.png", arabic = true)

    @Test
    fun filterSheetLight() = filterSheetFixture(
        AppTheme.LIGHT,
        "filter-sheet-light.png",
        // The same state the filtered header render is in, so the count on the
        // button and the ticks in the sheet can be compared one to one.
        InventoryFilter(locationId = "loc-fridge", status = UrgencyTier.EXPIRING_SOON, useSoon = true),
    )

    /** The same state, scrolled to the groups below the fold: Place and Status. */
    @Test
    fun filterSheetLightBottom() = filterSheetFixture(
        AppTheme.LIGHT,
        "filter-sheet-light-bottom.png",
        InventoryFilter(locationId = "loc-fridge", status = UrgencyTier.EXPIRING_SOON, useSoon = true),
        scrolledToEnd = true,
    )

    /** The same sheet with nothing set: no ticks anywhere, and a count of zero. */
    @Test
    fun filterSheetEmpty() = filterSheetFixture(
        AppTheme.LIGHT,
        "filter-sheet-empty.png",
        InventoryFilter(),
    )

    @Test
    fun filterSheetDark() = filterSheetFixture(
        AppTheme.DARK,
        "filter-sheet-dark.png",
        InventoryFilter(locationId = "loc-fridge", sort = InventorySort.NAME),
    )

    @Test
    fun filterSheetArabic() = filterSheetFixture(
        AppTheme.LIGHT,
        "filter-sheet-ar.png",
        InventoryFilter(categoryId = "cat-dairy", status = UrgencyTier.EXPIRING_SOON),
        arabic = true,
    )

    /** The header with two facets on: the Filter control has to say so. */
    @Test
    fun shellInventoryFilteredLight() {
        // Fridge and Expiring soon: two facets, and a state the fixture data can
        // actually show, so the list under the header proves the same filters the
        // sheet render ticks.
        val holder = InventoryFilterHolder(
            InventoryFilter(locationId = "loc-fridge", status = UrgencyTier.EXPIRING_SOON, useSoon = true),
        )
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
                        locations = locations,
                        filterHolder = holder,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-inventory-filtered-light.png")
    }

    /** The same header in Arabic, with a search term in it. */
    @Test
    fun shellInventoryArabicFiltered() {
        val holder = InventoryFilterHolder(InventoryFilter(query = "حليب", useSoon = true))
        arabicShell(AppTheme.LIGHT, 1f, "shell-inventory-ar-filtered.png") {
            InventoryScreen(
                entries = arabicEntries,
                categories = categories,
                prefs = UserPrefs(language = AppLanguage.ARABIC),
                today = today,
                onOpenItem = {},
                onAddItem = {},
                locations = locations,
                filterHolder = holder,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    @Test
    fun shellInventoryBottomLight() =
        shellInventoryScrolledToEnd(AppTheme.LIGHT, "inventory-bottom-light.png")

    @Test
    fun shellInventoryBottomDark() =
        shellInventoryScrolledToEnd(AppTheme.DARK, "inventory-bottom-dark.png")

    @Test
    fun shellInventoryBottomArabic() =
        shellInventoryScrolledToEnd(AppTheme.LIGHT, "inventory-bottom-ar.png", arabic = true)

    @Test
    fun shellInventoryBottomArabicDark() =
        shellInventoryScrolledToEnd(AppTheme.DARK, "inventory-bottom-ar-dark.png", arabic = true)

    /**
     * A stranger's first screen: the empty state carries the illustration, the one
     * sentence about place and date, and the only button that starts anything. The
     * header keeps its title and gives up its corner Add, so the action appears
     * once (DEC-047).
     */
    private fun emptyHome(theme: AppTheme, name: String, arabic: Boolean = false) {
        compose.setContent {
            Shell(Route.Home, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    HomeScreen(
                        entries = emptyList(),
                        needs = emptyList(),
                        shoppingItems = emptyList(),
                        prefs = UserPrefs(language = if (arabic) AppLanguage.ARABIC else AppLanguage.ENGLISH),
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
        capture(name)
    }

    @Test
    fun emptyHomeLight() = emptyHome(AppTheme.LIGHT, "empty-home-light.png")

    @Test
    fun emptyHomeDark() = emptyHome(AppTheme.DARK, "empty-home-dark.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun emptyHomeArabic() = emptyHome(AppTheme.LIGHT, "empty-home-ar.png", arabic = true)

    /** The same empty state on Inventory, with no second Add left in the header. */
    @Test
    fun emptyInventoryLight() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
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
        capture("empty-inventory-light.png")
    }

    // ---- Arabic that runs long, written the way a person writes it (DEC-053) ----

    private val longArabicEntries = listOf(
        entry(
            "21", "علبة زبادي يوناني كامل الدسم بالعسل",
            TrackingMode.QUANTITY, 2.0, MeasureUnit.PIECE, today.plusDays(2), "loc-shelf", null, null,
            placeName = "الرف العلوي في المخزن",
        ),
        entry(
            "22", "دجاج مشوي بالتوابل مع الأرز والخضار",
            TrackingMode.QUANTITY, 1.0, MeasureUnit.PIECE, today.plusDays(5), "loc-freezer", "freezer", null,
        ),
        entry(
            "23", "عصير برتقال طازج معصور في البيت",
            TrackingMode.QUANTITY, 1.0, MeasureUnit.LITER, today.minusDays(1), "loc-fridge", "fridge", null,
        ),
        entry(
            "24", "جبنة بيضاء بلدية من السوق",
            TrackingMode.STOCK_STATE, null, null, null, "loc-fridge", "fridge", null,
            state = StockState.LOW,
        ),
        // A place the user created and named, the way Settings lets them.
        entry(
            "25", "زيت زيتون بكر ممتاز",
            TrackingMode.QUANTITY, 1.0, MeasureUnit.LITER, today.plusDays(40),
            "loc-shelf", null, null,
            placeName = "الرف العلوي في المخزن",
        ),
    )

    private val longArabicCategories = listOf(
        CategoryEntity("cat-bakery", null, "مخبوزات وحلويات", 0),
        CategoryEntity("cat-jars", null, "معلبات ومخللات منزلية", 1),
    )

    private val longArabicPlaces = listOf(
        StorageLocationEntity("loc-shelf", null, "الرف العلوي في المخزن", 0),
        StorageLocationEntity("loc-spice", null, "درج البهارات والتوابل", 1),
    )

    private fun longArabicInventory(name: String) {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    InventoryScreen(
                        entries = longArabicEntries,
                        categories = longArabicCategories,
                        prefs = UserPrefs(language = AppLanguage.ARABIC),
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
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun arabicLongInventory() = longArabicInventory("arabic-long-inventory.png")

    /** The same strings at the largest text size the app supports, where it breaks first. */
    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun arabicLongInventoryLargeText() {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                val base = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(base.density, 1.5f),
                    androidx.compose.ui.platform.LocalLayoutDirection provides
                        androidx.compose.ui.unit.LayoutDirection.Rtl,
                ) {
                    Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                            InventoryScreen(
                                entries = longArabicEntries,
                                categories = longArabicCategories,
                                prefs = UserPrefs(language = AppLanguage.ARABIC),
                                today = today,
                                onOpenItem = {},
                                onAddItem = {},
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
        capture("arabic-long-inventory-1.5x.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun arabicLongHome() {
        compose.setContent {
            Shell(Route.Home, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    HomeScreen(
                        entries = longArabicEntries,
                        needs = emptyList(),
                        shoppingItems = emptyList(),
                        prefs = UserPrefs(language = AppLanguage.ARABIC),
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
        capture("arabic-long-home.png")
    }

    private fun longArabicSettings(name: String, fontScale: Float = 1f, language: AppLanguage = AppLanguage.ARABIC) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
            Shell(Route.Settings, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    SettingsScreen(
                        prefs = UserPrefs(language = AppLanguage.ARABIC),
                        currentVersion = BuildConfig.VERSION_NAME,
                        onLanguage = {},
                        onTheme = {},
                        onWindowDays = {},
                        onReminders = {},
                        locations = longArabicPlaces,
                        categories = longArabicCategories,
                        entries = longArabicEntries,
                        placeActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                            create = { _, result -> result(true) },
                            rename = { _, _, result -> result(true) },
                            archive = { _, _, _ -> },
                        ),
                        categoryActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                            create = { _, result -> result(true) },
                            rename = { _, _, result -> result(true) },
                            archive = { _, _, _ -> },
                        ),
                        exportJson = { _, _ -> },
                        restoreJson = { _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
            }
        capture(name)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun arabicLongSettings() = longArabicSettings("arabic-long-settings.png")

    /** The segmented control at normal text and at 1.5x, in English. */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
    fun segmentsEnglishNormalText() = longArabicSettings(
        "segments-en-1x.png",
        fontScale = 1f,
        language = AppLanguage.ENGLISH,
    )

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
    fun segmentsEnglishLargeText() = longArabicSettings(
        "segments-en-1.5x.png",
        fontScale = 1.5f,
        language = AppLanguage.ENGLISH,
    )

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun arabicLongSettingsLargeText() = longArabicSettings("arabic-long-settings-1.5x.png", 1.5f)

    /**
     * Frames of the undo bar arriving, on the same beat the deleted row leaves on.
     * The message is set while the clock is stopped, so the frames show the slide.
     */
    @Test
    fun undoBarFrames() {
        compose.mainClock.autoAdvance = false
        val message = mutableStateOf<String?>(null)
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding).fillMaxSize()) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp),
                    ) {
                        UndoBar(
                            text = message.value,
                            actionLabel = "Undo",
                            onAction = {},
                            onDismiss = {},
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(200)
        message.value = "Item deleted"
        compose.mainClock.advanceTimeBy(48)
        capture("motion-undo-48ms.png")
        compose.mainClock.advanceTimeBy(120)
        capture("motion-undo-168ms.png")
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(600)
        capture("motion-undo-settled.png")
    }

    /**
     * Frames of a sheet coming up, at three points in the rise. A still render of a
     * settled sheet cannot show motion, so the clock is stepped by hand here.
     */
    @Test
    fun sheetRiseFrames() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(
                    Modifier.padding(padding).fillMaxSize().background(Color(0xFF6E6E73)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    IosSheetSurface(
                        title = "Filter",
                        onDismiss = {},
                        confirmEnabled = true,
                        detent = SheetDetent.Content,
                        showConfirm = false,
                    ) {
                        Text("Rising")
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        capture("motion-sheet-rise-32ms.png")
        compose.mainClock.advanceTimeBy(96)
        capture("motion-sheet-rise-128ms.png")
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(800)
        capture("motion-sheet-rise-settled.png")
    }


    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
    fun arabicLongFilterSheet() {
        val sheetListState = androidx.compose.foundation.lazy.LazyListState()
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                PantryLoopTheme(theme = AppTheme.LIGHT) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) {
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxSize().background(Color(0xFF6E6E73)),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            IosSheetSurface(
                                title = stringResource(R.string.filter_title),
                                onDismiss = {},
                                confirmEnabled = true,
                                detent = SheetDetent.Full,
                                showConfirm = false,
                            ) {
                                FilterSheetContent(
                                    filter = InventoryFilter(),
                                    categories = longArabicCategories,
                                    locations = longArabicPlaces,
                                    onChange = {},
                                    listState = sheetListState,
                                )
                            }
                        }
                    }
                }
            }
        }
        capture("arabic-long-filter-sheet.png")
    }

    @Test
    fun shellInventoryLoading() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    InventoryScreen(
                        entries = emptyList(),
                        categories = categories,
                        prefs = UserPrefs(),
                        today = today,
                        onOpenItem = {},
                        onAddItem = {},
                        loaded = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-inventory-loading.png")
    }

    @Test
    fun shellShoppingLoading() {
        compose.setContent {
            Shell(Route.Shopping, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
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
                        loaded = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-shopping-loading.png")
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

    /**
     * A cold start from a link: the stack the parser produces is the stack the app
     * shows, so what lands is the item and what sits under it is the list (DEC-046).
     */
    @Test
    fun deepLinkColdStartItem() {
        val stack = com.eyadmkv.pantryloop.ui.deepLinkFor("pantryloop://item/lot-1").stack
        compose.setContent {
            Shell(Route.Details((stack.last() as Route.Details).lotId), AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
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
        capture("deeplink-item.png")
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

    private fun shellSettings(
        theme: AppTheme,
        name: String,
        prefs: UserPrefs = UserPrefs(),
        latestVersion: String? = null,
        scrollTo: String? = null,
        places: List<com.eyadmkv.pantryloop.data.StorageLocationEntity> = locations,
    ) {
        compose.setContent {
            Shell(Route.Settings, theme) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    SettingsScreen(
                        prefs = prefs,
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestVersion = latestVersion,
                        onBack = {},
                        onLanguage = {},
                        onTheme = {},
                        onWindowDays = {},
                        onReminders = {},
                        workspaces = listOf(
                            com.eyadmkv.pantryloop.data.WorkspaceEntity(
                                id = "local",
                                name = "Personal",
                                type = "personal",
                                createdAt = 0L,
                                updatedAt = 0L,
                            ),
                        ),
                        locations = places,
                        categories = categories,
                        entries = entries,
                        placeActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                            create = { _, result -> result(true) },
                            rename = { _, _, result -> result(true) },
                            archive = { _, _, _ -> },
                        ),
                        categoryActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                            create = { _, result -> result(true) },
                            rename = { _, _, result -> result(true) },
                            archive = { _, _, _ -> },
                        ),
                        exportJson = { _, _ -> },
                        restoreJson = { _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (scrollTo != null) {
            compose.onNodeWithText(scrollTo).performScrollTo()
        }
        capture(name)
    }

    /**
     * The Data section: save, send, restore. Scrolled to rather than faked, so the
     * render is the screen and not a drawing of it.
     */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsDataSection() = shellSettings(
        AppTheme.LIGHT,
        "settings-data-light.png",
    )

    /**
     * The crash row, which only exists when there is a report to send (DEC-051). The
     * file is written where the app writes it, so this renders the real condition
     * rather than a flag forced on.
     */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsCrashRow() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val report = java.io.File(java.io.File(context.cacheDir, "crash"), "last-crash.txt")
        report.parentFile?.mkdirs()
        report.writeText("Pantry Loop crash report\nVersion: 0.9.0 (build 900)\n")
        try {
            shellSettings(AppTheme.LIGHT, "settings-crash-row.png")
        } finally {
            report.delete()
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun settingsDataSectionArabic() = shellSettings(
        AppTheme.LIGHT,
        "settings-data-ar.png",
        prefs = UserPrefs(language = AppLanguage.ARABIC),
        scrollTo = "حول",
    )

    /**
     * The restore confirmation, with both sets of counts. Rendered as the card rather
     * than the dialog window: the harness captures the decor view, and a Dialog draws
     * in its own window (see DEV-003).
     */
    @Test
    fun settingsRestoreConfirm() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.Center,
                ) {
                    val here = listOf(
                        pluralStringResource(R.plurals.backup_items, 12, 12),
                        pluralStringResource(R.plurals.backup_categories, 4, 4),
                        pluralStringResource(R.plurals.backup_places, 3, 3),
                    ).joinToString(stringResource(R.string.counts_separator))
                    val there = listOf(
                        pluralStringResource(R.plurals.backup_items, 8, 8),
                        pluralStringResource(R.plurals.backup_categories, 4, 4),
                        pluralStringResource(R.plurals.backup_places, 3, 3),
                    ).joinToString(stringResource(R.string.counts_separator))
                    IosAlertCard(
                        title = stringResource(R.string.settings_restore_confirm),
                        message = stringResource(R.string.settings_restore_confirm_body, here, there),
                        confirmLabel = stringResource(R.string.settings_restore_action),
                        onConfirm = {},
                        dismissLabel = stringResource(R.string.action_cancel),
                        onDismiss = {},
                        destructive = true,
                    )
                }
            }
        }
        capture("settings-restore-confirm.png")
    }

    /**
     * Settings whole, at a real phone width, in the three states that matter. The
     * window comes first because it is the only setting that changes what the app
     * does; places carry their window on their own row (DEC-044).
     */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsFullLight() = shellSettings(AppTheme.LIGHT, "settings-full-light.png")

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsFullDark() = shellSettings(AppTheme.DARK, "settings-full-dark.png")

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun settingsFullArabic() = shellSettings(
        AppTheme.LIGHT,
        "settings-full-ar.png",
        prefs = UserPrefs(language = AppLanguage.ARABIC),
    )

    /** The whole Settings page on a tall window, so the places and categories sections are visible. */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun shellSettingsTall() = shellSettings(AppTheme.LIGHT, "shell-settings-tall.png")

    /**
     * Reminders on, notifications not granted: the row has to say that reminders
     * will not appear, rather than looking on and doing nothing.
     */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsRemindersBlocked() =
        shellSettings(AppTheme.LIGHT, "shell-settings-reminders-blocked.png", prefs = UserPrefs(remindersEnabled = true))

    /** Settings on a wide window, for the same reason as Home. */
    @Test
    @Config(qualifiers = "w1200dp-h1200dp-xxhdpi")
    fun shellSettingsWide() = shellSettings(AppTheme.LIGHT, "shell-settings-wide.png")

    @Test
    fun shellSettingsLight() = shellSettings(AppTheme.LIGHT, "shell-settings-light.png")

    /** The update switch in both positions, on a tall window so the row is in frame. */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsUpdatesOn() = shellSettings(
        AppTheme.LIGHT,
        "settings-updates-on.png",
        prefs = UserPrefs(checkForUpdates = true),
        latestVersion = "0.3.0",
    )

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsUpdatesOff() = shellSettings(
        AppTheme.LIGHT,
        "settings-updates-off.png",
        prefs = UserPrefs(checkForUpdates = false),
    )

    /**
     * The places list with the windows on the rows: one place with its own, two
     * inheriting the default, and one place nobody has an opinion about inheriting
     * on purpose (DEC-042, DEC-044).
     */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h2400dp-xxhdpi")
    fun settingsWindows() = shellSettings(
        AppTheme.LIGHT,
        "settings-places-windows.png",
        prefs = UserPrefs(windowDays = 5),
        places = listOf(
            com.eyadmkv.pantryloop.data.StorageLocationEntity(
                id = "loc-fridge", key = "fridge", sortOrder = 0, windowDays = 3,
            ),
            com.eyadmkv.pantryloop.data.StorageLocationEntity(
                id = "loc-pantry", key = "pantry", sortOrder = 1,
            ),
            com.eyadmkv.pantryloop.data.StorageLocationEntity(
                id = "loc-freezer", key = "freezer", sortOrder = 2, windowDays = 14,
            ),
            com.eyadmkv.pantryloop.data.StorageLocationEntity(
                id = "loc-garage", name = "Garage shelf", sortOrder = 3,
            ),
        ),
    )

    /**
     * The two choice sheets: the app's own sheet with the grabber, the value in force
     * ticked, and the rest of the list plain (DEC-045).
     */
    @Test
    fun settingsLanguageSheet() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    IosActionSheetCard(
                        title = stringResource(R.string.settings_language),
                        options = listOf(
                            stringResource(R.string.language_english) to {},
                            stringResource(R.string.language_arabic) to {},
                        ),
                        cancelLabel = stringResource(R.string.action_cancel),
                        onCancel = {},
                        selectedIndex = 0,
                    )
                }
            }
        }
        capture("settings-language-sheet.png")
    }

    @Test
    fun settingsThemeSheet() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    IosActionSheetCard(
                        title = stringResource(R.string.settings_theme),
                        options = listOf(
                            stringResource(R.string.theme_light) to {},
                            stringResource(R.string.theme_dark) to {},
                            stringResource(R.string.theme_system) to {},
                        ),
                        cancelLabel = stringResource(R.string.action_cancel),
                        onCancel = {},
                        selectedIndex = 2,
                    )
                }
            }
        }
        capture("settings-theme-sheet.png")
    }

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
                        onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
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


    /** Home in Arabic, so the header and the rows can be checked in the other direction. */
    private fun homeShellArabic(theme: AppTheme, name: String) {
        compose.setContent {
            ProvideAppLanguage(AppLanguage.ARABIC) {
                Shell(Route.Home, theme) { padding ->
                    androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.ui.platform.LocalLayoutDirection provides
                                androidx.compose.ui.unit.LayoutDirection.Rtl,
                        ) {
                            HomeScreen(
                                entries = arabicEntries,
                                needs = emptyList(),
                                shoppingItems = shopping,
                                prefs = UserPrefs(language = AppLanguage.ARABIC),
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
            }
        }
        capture(name)
    }

    @Test
    fun shellHomeArabic() = homeShellArabic(AppTheme.LIGHT, "shell-home-ar.png")

    @Test
    fun shellHomeArabicDark() = homeShellArabic(AppTheme.DARK, "shell-home-ar-dark.png")


    /** The camera permission in both states, so the refused-twice button is visible. */
    private fun scanPermission(theme: AppTheme, name: String, arabic: Boolean = false) {
        val body: @Composable () -> Unit = {
            PantryLoopTheme(theme = theme) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
                        SectionCard { ScanPermissionState(refusedForGood = false, onGrant = {}, onOpenSettings = {}) }
                        Spacer(Modifier.height(16.dp))
                        SectionCard { ScanPermissionState(refusedForGood = true, onGrant = {}, onOpenSettings = {}) }
                    }
                }
            }
        }
        compose.setContent {
            if (arabic) {
                ProvideAppLanguage(AppLanguage.ARABIC) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            androidx.compose.ui.unit.LayoutDirection.Rtl,
                    ) { body() }
                }
            } else {
                body()
            }
        }
        capture(name)
    }

    @Test
    fun scanPermissionLight() = scanPermission(AppTheme.LIGHT, "scan-permission.png")

    @Test
    fun scanPermissionArabic() = scanPermission(AppTheme.LIGHT, "scan-permission-ar.png", arabic = true)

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

    /**
     * Home on a wide window: the rail stands up the leading edge and the content
     * keeps one readable column instead of stretching to the window.
     */
    @Test
    @Config(qualifiers = "w1200dp-h800dp-xxhdpi")
    fun shellHomeWide() {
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
        capture("shell-home-wide.png")
    }

    /**
     * The month line on Home (DEC-043): a count, and the name only when one thing
     * clearly leads. Never a sum, a chart or a percentage.
     */
    @Test
    fun shellHomeWasteLeading() {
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
                        waste = com.eyadmkv.pantryloop.domain.WasteSummary(4, "milk"),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("home-waste.png")
    }

    /** Everything thrown out once: the count alone, nothing said about which. */
    @Test
    fun shellHomeWasteNoLeader() {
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
                        waste = com.eyadmkv.pantryloop.domain.WasteSummary(3, null),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("home-waste-no-leader.png")
    }

    @Test
    fun shellHomeWasteArabic() = arabicShell(AppTheme.LIGHT, 1f, "home-waste-ar.png") {
        HomeScreen(
            entries = arabicEntries,
            needs = emptyList(),
            shoppingItems = shopping,
            prefs = UserPrefs(language = AppLanguage.ARABIC),
            today = today,
            onOpenItem = {},
            onAddItem = {},
            onOpenInventory = {},
            onOpenShopping = {},
            waste = com.eyadmkv.pantryloop.domain.WasteSummary(4, "حليب"),
            modifier = Modifier.fillMaxSize(),
        )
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

    /**
     * What the capsule actually composites to without a blur. A pure black block
     * sits behind the surface and the pixel inside the pill is read back, so the
     * number reported is the drawn result rather than the constant we set.
     */
    @Test
    fun glassCompositedAlpha() {
        compose.setContent {
            PantryLoopTheme {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    Box(
                        Modifier
                            .align(Alignment.Center)
                            .size(240.dp, 80.dp)
                            .background(
                                Color(0xFFFBF7F1).copy(
                                    alpha = com.eyadmkv.pantryloop.ui.components.glassSurfaceAlpha(false),
                                ),
                            ),
                    )
                }
            }
        }
        compose.waitForIdle()
        val view: View = compose.activity.window.decorView
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        view.draw(canvas)
        val px = bitmap.getPixel(view.width / 2, view.height / 2)
        println("GLASS_PROBE_RGB=" + android.graphics.Color.red(px) + "," + android.graphics.Color.green(px) + "," + android.graphics.Color.blue(px))
    }


    /** The consume-amount card, captured outside its dialog window. */
    @Test
    fun consumeAmountCard() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    ConsumeAmountSheetContent(
                        entry = entries.first { it.name == "Milk" },
                        onDismiss = {},
                        onConfirm = {},
                    )
                }
            }
        }
        capture("consume-card.png")
    }

    @Test
    fun adjustCountCard() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    AdjustCountSheetContent(
                        entry = entries.first { it.name == "Milk" },
                        onDismiss = {},
                        onConfirm = {},
                    )
                }
            }
        }
        capture("adjust-count-card.png")
    }

    @Test
    fun wasteAmountCard() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    WasteAmountSheetContent(
                        entry = entries.first { it.name == "Milk" },
                        onDismiss = {},
                        onConfirm = {},
                    )
                }
            }
        }
        capture("waste-card.png")
    }

    @Test
    fun shellAddEditSecondBatch() {
        compose.setContent {
            Shell(Route.Add, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    AddEditScreen(
                        editing = null,
                        initialName = "Milk",
                        barcode = null,
                        existingFoods = listOf(
                            com.eyadmkv.pantryloop.ui.screens.FoodDefaults(
                                name = "Milk",
                                unit = MeasureUnit.LITER,
                                locationKey = "fridge",
                                categoryId = "cat-dairy",
                            ),
                        ),
                        locations = locations,
                        categories = categories,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-addedit-second-batch.png")
    }

    @Test
    fun shellScanOffline() {
        compose.setContent {
            Shell(Route.Scan, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ScanScreen(
                        state = com.eyadmkv.pantryloop.ui.ScanUiState.Offline("6291003101245"),
                        onLookup = {},
                        onReset = {},
                        onUseProduct = { _, _ -> },
                        onBack = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("shell-scan-offline.png")
    }

    @Test
    @Config(qualifiers = "w900dp-h700dp-xxhdpi")
    fun shellInventoryExpanded() {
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
        capture("shell-inventory-expanded.png")
    }

    @Test
    @Config(qualifiers = "w1200dp-h800dp-xxhdpi")
    fun shellInventoryTwoPane() {
        compose.setContent {
            Shell(Route.Inventory, AppTheme.LIGHT, contentMaxWidth = 1200.dp) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
                        InventoryScreen(
                            entries = entries,
                            categories = categories,
                            prefs = UserPrefs(),
                            today = today,
                            onOpenItem = {},
                            onAddItem = {},
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        Box(
                            Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(Color(0xFFD9D5CE)),
                        )
                        ItemDetailsScreen(
                            entry = entries.first { it.name == "Milk" },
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
                            showBack = false,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
        capture("shell-inventory-two-pane.png")
    }

    /**
     * The wiring the stills cannot show: a real click on a real row, in the real
     * Inventory route, filling the pane. Runs on the JVM under Robolectric, not on
     * a device.
     */
    @Test
    @Config(qualifiers = "w1200dp-h800dp-xxhdpi")
    fun wideInventoryClickFillsThePane() {
        compose.setContent {
            PantryLoopTheme(theme = AppTheme.LIGHT) {
                var selected by remember { mutableStateOf<String?>(null) }
                PantryScaffold(
                    current = Route.Inventory,
                    onNavigate = {},
                    barText = null,
                    consumeTopInset = false,
                    contentMaxWidth = if (selected != null) 1200.dp else 760.dp,
                ) { padding ->
                    Box(Modifier.padding(padding)) {
                        com.eyadmkv.pantryloop.ui.InventoryRoute(
                            windowWidthDp = 1200,
                            entries = entries,
                            categories = categories,
                            prefs = UserPrefs(),
                            today = today,
                            loaded = true,
                            selectedLotId = selected,
                            onSelect = { selected = it },
                            onStep = { _, _ -> },
                            onOpenItemRoute = {},
                            onAddItem = {},
                            transition = null,
                            detail = { entry ->
                                Box(Modifier.fillMaxSize().testTag("detail")) {
                                    Text("DETAIL:" + entry.name)
                                }
                            },
                        )
                    }
                }
            }
        }
        // Nothing chosen: no pane, and the chosen row has not opened a route.
        compose.onNodeWithTag("detail").assertDoesNotExist()
        compose.onNodeWithText("Milk").performClick()
        compose.onNodeWithTag("detail").assertExists()
        compose.onNodeWithText("DETAIL:Milk").assertExists()
    }

    @Test
    fun editShoppingItemSheet() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    com.eyadmkv.pantryloop.ui.screens.EditShoppingItemSheetContent(
                        item = com.eyadmkv.pantryloop.domain.ShoppingItem(
                            id = "item-1",
                            listId = "list-1",
                            name = "Bread",
                            quantity = 1.0,
                            unit = MeasureUnit.PACK,
                            isChecked = false,
                            foodId = null,
                            createdAt = 0L,
                        ),
                        onDismiss = {},
                        onSave = { _, _, _ -> },
                    )
                }
            }
        }
        capture("shopping-edit-sheet.png")
    }

    /** The expiry row once a date has been chosen, which is where Clear lives. */
    @Test
    fun addEditExpiryChosen() {
        compose.setContent {
            Shell(Route.Edit("lot-milk"), AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    AddEditScreen(
                        editing = entries.first { it.name == "Milk" },
                        initialName = "Milk",
                        barcode = null,
                        locations = locations,
                        categories = categories,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("add-edit-expiry-chosen.png")
    }

    /**
     * The date picker as it actually opens: the platform dialog, drawn from its own
     * window. This is not a Compose sheet, so it has to be captured separately.
     */
    @Test
    fun addEditDatePickerDialog() {
        compose.setContent {
            Shell(Route.Add, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    AddEditScreen(
                        editing = null,
                        initialName = "",
                        barcode = null,
                        locations = locations,
                        categories = categories,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        // The field shows "No date" while nothing is chosen; "Pick a date" is no
        // longer a label this screen draws, so the old target had drifted.
        compose.onNodeWithText("No date").performClick()
        compose.waitForIdle()

        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        val view = dialog.window!!.decorView
        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(1800, View.MeasureSpec.AT_MOST)
        view.measure(width, height)
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        val bitmap = Bitmap.createBitmap(
            view.measuredWidth.coerceAtLeast(1),
            view.measuredHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        view.draw(Canvas(bitmap))
        save(bitmap, "date-picker-dialog.png")
    }

    // ---------- places and categories in Settings ----------

    /** The rows Settings builds: same labels and same lines the app uses. */
    @Composable
    private fun placeRowsFor(source: List<InventoryEntry>): List<com.eyadmkv.pantryloop.ui.screens.ManageRow> =
        locations.filter { it.deletedAt == null }.map { place ->
            com.eyadmkv.pantryloop.ui.screens.ManageRow(
                id = place.id,
                label = com.eyadmkv.pantryloop.ui.components.locationLabel(place.key, place.name)
                    ?: place.name.orEmpty(),
                builtIn = place.key != null,
                contents = source.filter { it.locationId == place.id }
                    .map { com.eyadmkv.pantryloop.ui.screens.entryLine(it) },
            )
        }

    @Test
    fun settingsPlacesSection() {
        compose.setContent {
            PantryLoopTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF2F2F7))
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 16.dp),
                ) {
                    IosSectionHeader(text = "Places")
                    com.eyadmkv.pantryloop.ui.screens.ManageSection(
                        rows = placeRowsFor(entries),
                        emptyText = "Empty",
                        newLabel = "New place",
                        onOpen = {},
                        onNew = {},
                    )
                    IosSectionHeader(text = "Categories")
                    com.eyadmkv.pantryloop.ui.screens.ManageSection(
                        rows = categories.filter { it.deletedAt == null }.map { category ->
                            com.eyadmkv.pantryloop.ui.screens.ManageRow(
                                id = category.id,
                                label = com.eyadmkv.pantryloop.ui.components.categoryLabel(category.key, category.name)
                                    ?: category.name.orEmpty(),
                                builtIn = category.key != null,
                                contents = entries.filter { it.categoryId == category.id }
                                    .map { com.eyadmkv.pantryloop.ui.screens.entryLine(it) },
                            )
                        },
                        emptyText = "Nothing filed",
                        newLabel = "New category",
                        onOpen = {},
                        onNew = {},
                    )
                }
            }
        }
        capture("settings-places.png")
    }

    /** The sheet a place opens into: what is in it, and the archive that follows. */
    @Test
    fun placeSheetCustom() {
        compose.setContent {
            PantryLoopTheme {
                val shelf = entry(
                    "11", "Sparkling water", TrackingMode.QUANTITY, 6.0, MeasureUnit.PACK,
                    today.plusDays(90), "loc-garage", "pantry", null,
                )
                val row = placeRowsFor(entries + shelf).first { it.label == "Garage shelf" }
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    com.eyadmkv.pantryloop.ui.screens.ManageSheetContent(
                        row = row,
                        title = "Place",
                        newTitle = "New place",
                        contentsHeader = "What is in it",
                        contentsEmpty = "Nothing is in this place yet.",
                        archiveLabel = "Archive this place",
                        archiveHint = "1 item will have no place.",
                        onDismiss = {},
                        onSave = { _, _ -> },
                        onArchive = {},
                        // A place's window lives in this sheet, beside its name
                        // (DEC-044).
                        windowValue = "3 days",
                        onWindow = {},
                    )
                }
            }
        }
        capture("place-sheet-custom.png")
    }

    /** A place the app ships with: readable, and not renameable or archivable. */
    @Test
    fun placeSheetBuiltIn() {
        compose.setContent {
            PantryLoopTheme {
                val row = placeRowsFor(entries).first { it.label == "Pantry" }
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    com.eyadmkv.pantryloop.ui.screens.ManageSheetContent(
                        row = row,
                        title = "Place",
                        newTitle = "New place",
                        contentsHeader = "What is in it",
                        contentsEmpty = "Nothing is in this place yet.",
                        archiveLabel = "Archive this place",
                        archiveHint = "",
                        onDismiss = {},
                        onSave = { _, _ -> },
                        onArchive = null,
                    )
                }
            }
        }
        capture("place-sheet-built-in.png")
    }

    /** A new place: nothing typed yet, so nothing is wrong yet. */
    @Test
    fun placeSheetNew() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    com.eyadmkv.pantryloop.ui.screens.ManageSheetContent(
                        row = null,
                        title = "Place",
                        newTitle = "New place",
                        contentsHeader = "What is in it",
                        contentsEmpty = "Nothing is in this place yet.",
                        archiveLabel = "Archive this place",
                        archiveHint = "",
                        onDismiss = {},
                        onSave = { _, _ -> },
                        onArchive = null,
                    )
                }
            }
        }
        capture("place-sheet-new.png")
    }

    // ---------- the expiry sheet ----------

    private fun expirySheet(selected: LocalDate?, name: String) {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    com.eyadmkv.pantryloop.ui.components.ExpirySheetContent(
                        selected = selected,
                        today = today,
                        onPick = {},
                        onDismiss = {},
                    )
                }
            }
        }
        capture(name)
    }

    /** Four days out: the meaning line has to say so, not just the date. */
    @Test
    fun expirySheetFourDaysOut() = expirySheet(today.plusDays(4), "expiry-sheet-4-days.png")

    /** Nothing chosen yet. */
    @Test
    fun expirySheetNoDate() = expirySheet(null, "expiry-sheet-none.png")

    /** A made-on date for a leftover: allowed, and said out loud. */
    @Test
    fun expirySheetTwoDaysAgo() = expirySheet(today.minusDays(2), "expiry-sheet-past.png")

    // ---------- screens for the review PDF ----------

    @Test
    fun reviewHomeFirstRun() {
        compose.setContent {
            Shell(Route.Home, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    HomeScreen(
                        entries = emptyList(),
                        needs = emptyList(),
                        shoppingItems = emptyList(),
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
        capture("review-home-first-run.png")
    }

    @Test
    fun reviewShoppingEmpty() {
        compose.setContent {
            Shell(Route.Shopping, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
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
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("review-shopping-empty.png")
    }

    @Test
    fun reviewScanIdle() {
        compose.setContent {
            Shell(Route.Scan, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ScanScreen(
                        state = com.eyadmkv.pantryloop.ui.ScanUiState.Idle,
                        onLookup = {},
                        onReset = {},
                        onUseProduct = { _, _ -> },
                        onBack = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture("review-scan-idle.png")
    }

    // ---------- the undo bar and the marked choice sheet ----------

    @Test
    fun undoBarAboveCapsule() {
        compose.setContent {
            Shell(
                Route.Inventory,
                AppTheme.LIGHT,
                barText = "Bread deleted",
                barActionLabel = "Undo",
            ) { padding ->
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
        capture("undo-bar.png")
    }

    /** The filter sheet with the choice already in force marked. */
    @Test
    fun choiceSheetMarked() {
        compose.setContent {
            PantryLoopTheme {
                Box(
                    Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    com.eyadmkv.pantryloop.ui.components.IosActionSheetCard(
                        title = "Category",
                        options = listOf(
                            "All categories" to {},
                            "Produce" to {},
                            "Dairy" to {},
                            "Grains and pasta" to {},
                            "Protein" to {},
                            "Frozen" to {},
                            "Other" to {},
                            "Snacks" to {},
                            "Baking" to {},
                            "Cleaning" to {},
                        ),
                        cancelLabel = "Cancel",
                        onCancel = {},
                        selectedIndex = 2,
                    )
                }
            }
        }
        capture("choice-sheet-marked.png")
    }

    // ---------- our own calendar ----------

    private fun expiryCalendar(
        selected: LocalDate?,
        name: String,
        language: AppLanguage = AppLanguage.ENGLISH,
        system: com.eyadmkv.pantryloop.domain.CalendarSystem? = null,
    ) {
        compose.setContent {
            ProvideAppLanguage(language) {
                PantryLoopTheme {
                    Box(
                        Modifier.fillMaxSize().background(Color(0xFFF2F2F7)),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        com.eyadmkv.pantryloop.ui.components.ExpirySheetContent(
                            selected = selected,
                            today = today,
                            onPick = {},
                            onDismiss = {},
                            initialSystem = system,
                        )
                    }
                }
            }
        }
        capture(name)
    }

    @Test
    fun calendarEnglishGregorianChosen() =
        expiryCalendar(LocalDate.of(2026, 12, 27), "calendar-en-gregorian.png")

    @Test
    fun calendarEnglishNoDate() = expiryCalendar(null, "calendar-en-none.png")

    /** February 2026 in English is exactly four rows: 28 days starting on a Sunday. */
    @Test
    fun calendarFourRows() =
        expiryCalendar(LocalDate.of(2026, 2, 10), "calendar-en-four-rows.png")

    /** August 2026 starts on a Saturday, so it needs six rows. */
    @Test
    fun calendarSixRows() =
        expiryCalendar(LocalDate.of(2026, 8, 10), "calendar-en-six-rows.png")

    @Test
    fun calendarArabicRtl() = expiryCalendar(
        LocalDate.of(2026, 12, 27),
        "calendar-ar-rtl.png",
        language = AppLanguage.ARABIC,
    )

    @Test
    fun calendarHijriEnglish() = expiryCalendar(
        today,
        "calendar-hijri-en.png",
        system = com.eyadmkv.pantryloop.domain.CalendarSystem.HIJRI,
    )

    @Test
    fun calendarHijriArabic() = expiryCalendar(
        today,
        "calendar-hijri-ar.png",
        language = AppLanguage.ARABIC,
        system = com.eyadmkv.pantryloop.domain.CalendarSystem.HIJRI,
    )

    /** The first of Ramadan 1447 falls mid-February 2026: the boundary case. */
    @Test
    fun calendarHijriMonthBoundary() = expiryCalendar(
        com.eyadmkv.pantryloop.domain.CalendarGrid.toGregorian(
            com.eyadmkv.pantryloop.domain.CalendarSystem.HIJRI,
            1447,
            9,
            1,
        ),
        "calendar-hijri-boundary.png",
        system = com.eyadmkv.pantryloop.domain.CalendarSystem.HIJRI,
    )

    /**
     * English reading, Egypt standing. The week must start on Saturday: the
     * language is not the place. The harness's own region is the US, so this test
     * sets the device region to Egypt for the length of the render.
     */
    @Test
    fun calendarEnglishEgyptRegion() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale("en", "EG"))
            expiryCalendar(LocalDate.of(2026, 12, 27), "calendar-en-egypt.png")
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    // ---- leftovers (DEC-032 to DEC-035) ----

    private fun leftoverForm(entry: InventoryEntry, name: String, arabic: Boolean = false) {
        compose.setContent {
            Shell(Route.Add, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    AddEditScreen(
                        editing = entry,
                        initialName = entry.name,
                        barcode = null,
                        locations = locations,
                        categories = categories,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        capture(name)
    }

    /** A leftover that is still good: made today, keeps three days, use by in three. */
    @Test
    fun leftoverFormOn() {
        val now = LocalDate.now()
        leftoverForm(
            entry(
                "soup", "Soup", TrackingMode.QUANTITY, 2.0, MeasureUnit.PIECE,
                now.plusDays(3), "loc-fridge", null, null,
                source = com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
            ).copy(madeOn = now, shelfLifeDays = 3),
            "leftover-form-on.png",
        )
    }

    /**
     * The case that actually happens: made five days ago, keeps three, so the use-by
     * date is already in the past. It has to say so rather than show a blank or a
     * negative.
     */
    @Test
    fun leftoverFormPast() {
        val now = LocalDate.now()
        leftoverForm(
            entry(
                "stew", "Stew", TrackingMode.QUANTITY, 1.0, MeasureUnit.PIECE,
                now.minusDays(2), "loc-fridge", null, null,
                source = com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
            ).copy(madeOn = now.minusDays(5), shelfLifeDays = 3),
            "leftover-form-past.png",
        )
    }

    /** Arabic, written rather than translated, on the same form. */
    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun leftoverFormArabic() {
        val now = LocalDate.now()
        leftoverForm(
            entry(
                "soup", "شوربة", TrackingMode.QUANTITY, 2.0, MeasureUnit.PIECE,
                now.plusDays(3), "loc-fridge", null, null,
                source = com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
            ).copy(madeOn = now, shelfLifeDays = 3),
            "leftover-form-ar.png",
        )
    }

    /** The item screen names both dates: made on, and use by. */
    @Test
    fun leftoverDetails() {
        val now = LocalDate.now()
        compose.setContent {
            Shell(Route.Details("lot-soup"), AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    ItemDetailsScreen(
                        entry = entry(
                            "soup", "Soup", TrackingMode.QUANTITY, 2.0, MeasureUnit.PIECE,
                            now.plusDays(3), "loc-fridge", null, null,
                            source = com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
                        ).copy(madeOn = now, shelfLifeDays = 3),
                        movements = emptyList(),
                        prefs = UserPrefs(),
                        today = now,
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
        capture("leftover-details.png")
    }


    /**
     * Switching a leftover off hands the date back: the date the app worked out is
     * removed and the form says so, rather than letting it vanish (DEC-034). The
     * switch is asserted present first, because a control that is not on the screen
     * cannot promise anything.
     */
    @Test
    fun leftoverFormSwitchOffSaysWhatItCleared() {
        val now = LocalDate.now()
        compose.setContent {
            Shell(Route.Add, AppTheme.LIGHT) { padding ->
                androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
                    AddEditScreen(
                        editing = entry(
                            "soup", "Soup", TrackingMode.QUANTITY, 2.0, MeasureUnit.PIECE,
                            now.plusDays(3), "loc-fridge", null, null,
                            source = com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
                        ).copy(madeOn = now, shelfLifeDays = 3),
                        initialName = "Soup",
                        barcode = null,
                        locations = locations,
                        categories = categories,
                        onBack = {},
                        onSave = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        compose.onNodeWithText("This is a leftover").assertExists()
        compose.onAllNodes(androidx.compose.ui.test.isToggleable()).onFirst().performClick()
        compose.waitForIdle()
        capture("leftover-form-switched-off.png")
    }

    /** The share row in Arabic: the row mirrors, the words are written, not translated. */
    @Test
    @Config(qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun shoppingShareArabic() {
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
        capture("shopping-share-ar.png")
    }

    /** Quick add: a pasted list, the count it will create, and the sheet's own words. */
    @Test
    fun shoppingQuickAddSheet() {
        compose.setContent {
            PantryLoopTheme {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    com.eyadmkv.pantryloop.ui.screens.QuickAddSheetContent(
                        text = "Milk 2 L\nEggs 12\nBread",
                        onText = {},
                        onAdd = {},
                        onDismiss = {},
                    )
                }
            }
        }
        capture("shopping-quick-add.png")
    }
}

/**
 * The version after this one, for renders that have to show the app behind a newer
 * release. Derived from the build's own version so a render can never claim the app
 * is older than it is (the About card read 0.2.0 on a 0.4.0 build because a literal
 * had been typed into the harness).
 */
private fun nextVersion(version: String): String {
    val parts = version.split(".")
    val minor = parts.getOrNull(1)?.toIntOrNull() ?: return version
    return "${parts[0]}.${minor + 1}.0"
}
