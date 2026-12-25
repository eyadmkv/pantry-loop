package com.eyadmkv.pantryloop.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.components.RowTransitionScope
import com.eyadmkv.pantryloop.ui.screens.AddEditScreen
import com.eyadmkv.pantryloop.ui.screens.HomeScreen
import com.eyadmkv.pantryloop.ui.screens.InventoryScreen
import com.eyadmkv.pantryloop.ui.screens.ItemDetailsScreen
import com.eyadmkv.pantryloop.ui.screens.ScanScreen
import com.eyadmkv.pantryloop.ui.screens.LicencesScreen
import com.eyadmkv.pantryloop.ui.screens.SettingsScreen
import com.eyadmkv.pantryloop.ui.screens.ShoppingScreen
import java.time.LocalDate

sealed interface Route {
    data object Home : Route
    data object Inventory : Route
    data object Shopping : Route
    data object Settings : Route
    data class Details(val lotId: String) : Route

    /** Settings with one place already open, for a link that names a place (DEC-046). */
    data class Place(val placeId: String) : Route
    data object Add : Route
    data class Edit(val lotId: String) : Route
    data object Scan : Route

    /** The licence texts the app owes: the app and its libraries, the fonts, the icons. */
    data object Licences : Route

    /** The update notice, shown at launch and only when a newer version is required. */
    data object Update : Route
}

/** Where the autoupdater sends people. There is no in-app installer to send them to. */
const val RELEASES_URL = "https://github.com/eyadmkv/pantry-loop/releases"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PantryApp(
    vm: PantryViewModel = viewModel(),
    /** A link the app was opened or brought forward with, if any (DEC-046). */
    deepLink: String? = null,
    /** Called once the link has been turned into the stack, so it is not applied twice. */
    onDeepLinkHandled: () -> Unit = {},
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val needs by vm.needs.collectAsStateWithLifecycle()
    val foods by vm.foods.collectAsStateWithLifecycle()
    // One set of defaults per food, taken from a lot that already exists.
    val foodDefaults = remember(entries) {
        entries.groupBy { it.foodId }.map { (_, lots) ->
            // The freshest lot: the room a thing was last put in is the room it
            // is probably in. Ties broken by id so the answer cannot wobble
            // between runs on equal timestamps.
            val lot = lots.maxWithOrNull(compareBy({ it.createdAt }, { it.lotId }))!!
            com.eyadmkv.pantryloop.ui.screens.FoodDefaults(
                name = lot.name,
                unit = lot.unit,
                locationKey = lot.locationKey,
                categoryId = lot.categoryId,
            )
        }
    }
    val shoppingItems by vm.shoppingItems.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val workspaces by vm.workspaces.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val waste by vm.waste.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    // The version in force, read from the package rather than typed twice.
    val context = androidx.compose.ui.platform.LocalContext.current
    val currentVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "0.0.0"
    }
    // What a check says is required. Nothing publishes this yet, so it starts
    // empty, which reads as UNKNOWN and never blocks. Only a readable, newer
    // requirement produces the screen.
    var requiredVersion by rememberSaveable { mutableStateOf<String?>(null) }
    // The newest release, read from the project's releases feed. Only fetched when
    // the check is switched on: off means the request is never made, not made and
    // ignored. A failed or unreadable answer leaves this null and the row silent.
    var latestVersion by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(currentVersion, prefs.checkForUpdates) {
        latestVersion = if (prefs.checkForUpdates) {
            com.eyadmkv.pantryloop.data.UpdateFeed.latestTag()
        } else {
            null
        }
    }
    val updateCheck = remember(currentVersion, requiredVersion, prefs.checkForUpdates) {
        com.eyadmkv.pantryloop.domain.updateCheckFor(
            currentVersion,
            requiredVersion,
            prefs.checkForUpdates,
        )
    }

    val stack = remember {
        mutableStateListOf<Route>(
            if (updateCheck.state == com.eyadmkv.pantryloop.domain.UpdateState.BEHIND) {
                Route.Update
            } else {
                // Up to date, or a check that could not be read: straight in, with
                // no interstitial and nothing to tap.
                Route.Home
            },
        )
    }
    val current = stack.last()

    // System back is one screen back, the same as the in-app Cancel or the chevron.
    // Without this, back fell through to the Activity and finished it, so the first
    // back press on any deep screen left the app. At the root there is nothing to
    // pop, so the system has it and back closes the app as it should (DEC-056).
    BackHandler(enabled = stack.size > 1) {
        stack.removeAt(stack.lastIndex)
    }

    // A link replaces the stack rather than pushing onto it: the person arrived
    // from outside, so what is under the destination is the destination's parent,
    // not whatever screen happened to be open when the app was last used.
    LaunchedEffect(deepLink) {
        if (deepLink == null) return@LaunchedEffect
        val target = deepLinkFor(deepLink)
        stack.clear()
        stack.addAll(target.stack.distinct())
        onDeepLinkHandled()
    }

    // Which lot the wide Inventory shows beside the list. Hoisted here because
    // the shell needs it to choose the width of the content column.
    var selectedLotId by rememberSaveable { mutableStateOf<String?>(null) }
    // Search, segment and filter live here, above the navigation, so a trip into
    // an item and back finds the list exactly as it was left (screens.md §2).
    val filterHolder = com.eyadmkv.pantryloop.ui.rememberInventoryFilterHolder()
    var addPrefill by remember { mutableStateOf<String?>(null) }
    var addBarcode by remember { mutableStateOf<String?>(null) }

    // One bar, one window. A new message replaces whatever was showing, and the
    // earlier undo closes with it: the person is looking at the newest action.
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        kotlinx.coroutines.delay(6_000)
        vm.consumeMessage()
    }

    androidx.compose.foundation.layout.BoxWithConstraints {
    // The window's width, not the content column's: the two-pane decision cannot
    // depend on the measure it goes on to choose, or nothing would ever trigger it.
    val windowWidthDp = maxWidth.value.toInt()
    PantryScaffold(
        contentMaxWidth = if (
            current is Route.Inventory &&
            selectedLotId != null &&
            windowWidthDp >= TWO_PANE_MIN_WIDTH_DP
        ) {
            1200.dp
        } else {
            760.dp
        },
        current = current,
        onNavigate = { route ->
            stack.clear()
            stack.add(route)
        },
        barText = message?.text,
        barActionLabel = message?.undoLabel,
        onBarAction = { message?.undo?.invoke() },
        onBarDismiss = { vm.consumeMessage() },
        consumeTopInset = current !is Route.Inventory,
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(com.eyadmkv.pantryloop.ui.theme.Motion.standard)) +
                            scaleIn(
                                animationSpec = tween(com.eyadmkv.pantryloop.ui.theme.Motion.standard),
                                initialScale = 0.98f,
                            ))
                            .togetherWith(fadeOut(animationSpec = tween(com.eyadmkv.pantryloop.ui.theme.Motion.fast)))
                    },
                    label = "route",
                ) { route ->
                    val transition = RowTransitionScope(this@SharedTransitionLayout, this@AnimatedContent)
            when (route) {
                Route.Home -> HomeScreen(
                    entries = entries,
                    needs = needs,
                    shoppingItems = shoppingItems,
                    prefs = prefs,
                    today = today,
                    onOpenItem = { stack.add(Route.Details(it.lotId)) },
                    onAddItem = {
                        addPrefill = null
                        addBarcode = null
                        stack.add(Route.Add)
                    },
                    onOpenInventory = { stack.clear(); stack.add(Route.Inventory) },
                    onOpenShopping = { stack.clear(); stack.add(Route.Shopping) },
                    waste = waste,
                )

                Route.Inventory -> InventoryRoute(
                    windowWidthDp = windowWidthDp,
                    entries = entries,
                    categories = categories,
                    prefs = prefs,
                    today = today,
                    loaded = loaded,
                    selectedLotId = selectedLotId,
                    onSelect = { selectedLotId = it },
                    onStep = { entry, delta -> vm.stepQuantity(entry, delta) },
                    onOpenItemRoute = { stack.add(Route.Details(it.lotId)) },
                    onAddItem = {
                        addPrefill = null
                        addBarcode = null
                        stack.add(Route.Add)
                    },
                    transition = transition,
                    filterHolder = filterHolder,
                    locations = locations,
                    detail = { entry ->
                        LotDetailsPane(
                            entry = entry,
                            vm = vm,
                            prefs = prefs,
                            today = today,
                            locations = locations,
                            transition = transition,
                            onClose = { selectedLotId = null },
                            onEdit = { stack.add(Route.Edit(entry.lotId)) },
                        )
                    },
                )

                Route.Shopping -> ShoppingScreen(
                    items = shoppingItems,
                    needs = needs,
                    onAdd = { vm.addShoppingItem(it) },
                    onToggle = { vm.toggleChecked(it) },
                    onRemove = { vm.removeShoppingItem(it) },
                    onAddNeed = { vm.addNeed(it) },
                    onAddAllNeeds = { vm.addAllNeeds() },
                    onConvert = { vm.convertToInventory(it, locations.firstOrNull()?.id) },
                    onClearChecked = { vm.clearChecked() },
                    // Plain text out through the system share sheet: no account, no
                    // link, nothing of ours in the middle.
                    onAddMany = { lines ->
                        lines.forEach { line -> vm.addShoppingItem(line.name, line.quantity, line.unit) }
                    },
                    onShare = { text ->
                        runCatching {
                            context.startActivity(
                                android.content.Intent.createChooser(
                                    android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(android.content.Intent.EXTRA_TEXT, text)
                                    },
                                    context.getString(R.string.shopping_share_chooser),
                                ),
                            )
                        }
                    },
                    onEditItem = { item, name, quantity, unit ->
                        vm.editShoppingItem(item, name, quantity, unit)
                    },
                    loaded = loaded,
                )

                Route.Settings, is Route.Place -> SettingsScreen(
                    prefs = prefs,
                    // A place link opens Settings with that place's sheet already up,
                    // so the person lands on the thing the link named (DEC-046).
                    initialPlace = (route as? Route.Place)?.placeId,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onOpenLicences = { stack.add(Route.Licences) },
                    onLanguage = { vm.setLanguage(it) },
                    onTheme = { vm.setTheme(it) },
                    onWindowDays = { vm.setWindowDays(it) },
                    onReminders = { enabled -> vm.setReminders(enabled) },
                    onPlaceWindow = { placeId, days -> vm.setPlaceWindow(placeId, days) },
                    onCheckForUpdates = { enabled -> vm.setCheckForUpdates(enabled) },
                    currentVersion = currentVersion,
                    // Null until a check has found something newer, or for good when
                    // the check is off or the answer could not be read.
                    latestVersion = latestVersion,
                    onOpenReleases = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(RELEASES_URL),
                                ),
                            )
                        }
                    },
                    workspaces = workspaces,
                    locations = locations,
                    categories = categories,
                    entries = entries,
                    placeActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                        create = { name, result -> vm.createPlace(name, result) },
                        rename = { id, name, result -> vm.renamePlace(id, name, result) },
                        archive = { id, label, count -> vm.archivePlace(id, label, count) },
                    ),
                    categoryActions = com.eyadmkv.pantryloop.ui.screens.ManageActions(
                        create = { name, result -> vm.createCategory(name, result) },
                        rename = { id, name, result -> vm.renameCategory(id, name, result) },
                        archive = { id, label, count -> vm.archiveCategory(id, label, count) },
                    ),
                    exportJson = { onReady, onError -> vm.exportJson(onReady, onError) },
                    restoreJson = { json, onDone, onError -> vm.restoreJson(json, onDone, onError) },
                    undoRestore = { onDone, onError -> vm.undoRestore(onDone, onError) },
                )

                Route.Licences -> LicencesScreen(
                    onBack = { stack.removeAt(stack.lastIndex) },
                )

                is Route.Details -> {
                    val entry = entries.firstOrNull { it.lotId == route.lotId }
                    if (entry == null) {
                        LaunchedEffect(route.lotId) { stack.removeAt(stack.lastIndex) }
                    } else {
                        val movements by remember(route.lotId) { vm.movementFlow(route.lotId) }
                            .collectAsStateWithLifecycle(initialValue = emptyList())
                        ItemDetailsScreen(
                            entry = entry,
                            movements = movements,
                            prefs = prefs,
                            today = today,
                            locations = locations,
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onEdit = { stack.add(Route.Edit(entry.lotId)) },
                            onUsedUp = { vm.markUsedUp(entry) },
                            onConsumeOne = { vm.consumeOne(entry) },
                            onConsumeAmount = { amount -> vm.consumeAmount(entry, amount) },
                            onAdjustTo = { amount -> vm.adjustTo(entry, amount) },
                            onRecordWaste = { amount -> vm.recordWaste(entry, amount) },
                            onDelete = {
                                vm.deleteLot(entry)
                                stack.removeAt(stack.lastIndex)
                            },
                            onAddToShopping = { vm.addToShopping(entry) },
                            onSetState = { vm.setStockState(entry, it) },
                            onMove = { locationId -> vm.transfer(entry, locationId) },
                            onSetExpiry = { date -> vm.setExpiry(entry, date) },
                            transition = transition,
                        )
                    }
                }

                Route.Add -> AddEditScreen(
                    editing = null,
                    initialName = addPrefill ?: "",
                    barcode = addBarcode,
                    existingFoods = foodDefaults,
                    locations = locations,
                    categories = categories,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onSave = { name, mode, quantity, unit, state, expiry, locationId, notes, low, categoryId, isLeftover, madeOn, shelfLife ->
                        vm.addItem(
                            name = name,
                            trackingMode = mode,
                            quantity = quantity,
                            unit = unit,
                            stockState = state,
                            expiryDate = expiry,
                            locationId = locationId,
                            notes = notes,
                            lowThreshold = low,
                            categoryId = categoryId,
                            isLeftover = isLeftover,
                            madeOn = madeOn,
                            shelfLifeDays = shelfLife,
                            barcode = addBarcode,
                        ) {
                            stack.removeAt(stack.lastIndex)
                        }
                    },
                )

                is Route.Edit -> {
                    val entry = entries.firstOrNull { it.lotId == route.lotId }
                    if (entry == null) {
                        LaunchedEffect(route.lotId) { stack.removeAt(stack.lastIndex) }
                    } else {
                        AddEditScreen(
                            editing = entry,
                            initialName = entry.name,
                            barcode = null,
                            locations = locations,
                            categories = categories,
                            onBack = { stack.removeAt(stack.lastIndex) },
                            onSave = { name, _, quantity, unit, state, expiry, locationId, notes, _, categoryId, _, madeOn, shelfLife ->
                                vm.editItem(
                                    lotId = entry.lotId,
                                    name = name,
                                    quantity = quantity,
                                    unit = unit,
                                    stockState = state,
                                    expiryDate = expiry,
                                    locationId = locationId,
                                    notes = notes,
                                    categoryId = categoryId,
                                    madeOn = madeOn,
                                    shelfLifeDays = shelfLife,
                                ) { stack.removeAt(stack.lastIndex) }
                            },
                        )
                    }
                }

                Route.Update -> com.eyadmkv.pantryloop.ui.screens.UpdateScreen(
                    state = updateCheck.state,
                    currentVersion = currentVersion,
                    requiredVersion = requiredVersion,
                    onAction = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(RELEASES_URL),
                                ),
                            )
                        }
                    },
                    // The second way out: a re-check that cannot confirm a newer
                    // requirement lets the person into the app. A check that fails
                    // is not a reason to hold anyone out of their kitchen.
                    onDisableUpdates = {
                        vm.setCheckForUpdates(false)
                        requiredVersion = null
                        stack.clear()
                        stack.add(Route.Home)
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                Route.Scan -> ScanScreen(
                    state = scanState,
                    onLookup = { vm.lookupBarcode(it) },
                    onReset = { vm.resetScan() },
                    onUseProduct = { name, barcode ->
                        addPrefill = name
                        addBarcode = barcode
                        vm.resetScan()
                        stack.clear()
                        stack.add(Route.Inventory)
                        stack.add(Route.Add)
                    },
                    onAddByName = { barcode ->
                        addPrefill = ""
                        addBarcode = barcode
                        vm.resetScan()
                        stack.clear()
                        stack.add(Route.Inventory)
                        stack.add(Route.Add)
                    },
                    onBack = {
                        vm.resetScan()
                        stack.removeAt(stack.lastIndex)
                    },
                )
            }
                }
            }
        }
    }

    }

    // The Scan entry point sits on Inventory as a single action, not a floating button.
    LaunchedEffect(current) {
        if (current is Route.Inventory) {
            // no-op: the scan action is rendered by the screen's add flow
        }
    }
}

/** Convenience for the Add screen's "scan instead" entry, used by the inventory header. */
fun TrackingMode.isQuantity(): Boolean = this == TrackingMode.QUANTITY

/**
 * The item screen as a pane. The same composable the phone pushes as a route, so
 * there is one item screen in the app and the pane is only a container for it.
 */
@Composable
private fun LotDetailsPane(
    entry: com.eyadmkv.pantryloop.domain.InventoryEntry,
    vm: PantryViewModel,
    prefs: com.eyadmkv.pantryloop.data.UserPrefs,
    today: java.time.LocalDate,
    locations: List<com.eyadmkv.pantryloop.data.StorageLocationEntity>,
    transition: RowTransitionScope,
    onClose: () -> Unit,
    onEdit: () -> Unit,
) {
    val movements by remember(entry.lotId) { vm.movementFlow(entry.lotId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    ItemDetailsScreen(
        entry = entry,
        movements = movements,
        prefs = prefs,
        today = today,
        locations = locations,
        onBack = onClose,
        onEdit = onEdit,
        showBack = false,
        onUsedUp = { vm.markUsedUp(entry) },
        onConsumeOne = { vm.consumeOne(entry) },
        onConsumeAmount = { amount -> vm.consumeAmount(entry, amount) },
        onAdjustTo = { amount -> vm.adjustTo(entry, amount) },
        onRecordWaste = { amount -> vm.recordWaste(entry, amount) },
        onDelete = {
            vm.deleteLot(entry)
            onClose()
        },
        onAddToShopping = { vm.addToShopping(entry) },
        onSetState = { vm.setStockState(entry, it) },
        onMove = { locationId -> vm.transfer(entry, locationId) },
        transition = transition,
    )
}

/** Which of the two Inventory shapes a window gets. Pure, so it can be tested without a screen. */
internal enum class InventoryLayout { LIST_ONLY, LIST_AND_DETAIL }

/**
 * A second pane only when there is a wide window *and* something to put in it.
 * A two-pane with an empty right side is worse than one column, so a wide window
 * with nothing chosen stays a list.
 */
internal fun inventoryLayout(widthDp: Int, hasSelection: Boolean): InventoryLayout =
    if (widthDp >= TWO_PANE_MIN_WIDTH_DP && hasSelection) {
        InventoryLayout.LIST_AND_DETAIL
    } else {
        InventoryLayout.LIST_ONLY
    }

/**
 * Where the second pane is worth having. Each pane has to stay a comfortable
 * column of rows, so this is higher than the width where the rail appears: a rail
 * only needs room for itself, a second pane needs room for a second column.
 */
internal const val TWO_PANE_MIN_WIDTH_DP = 1000

/**
 * The Inventory screen with its two shapes. Wide and with a chosen lot, the list
 * keeps the left pane and the item opens beside it; otherwise one column, and a
 * chosen row opens the item as a route. The decision is [inventoryLayout], which
 * is a pure function so it can be tested without a screen.
 */
@Composable
internal fun InventoryRoute(
    windowWidthDp: Int,
    entries: List<com.eyadmkv.pantryloop.domain.InventoryEntry>,
    categories: List<com.eyadmkv.pantryloop.data.CategoryEntity>,
    prefs: com.eyadmkv.pantryloop.data.UserPrefs,
    today: java.time.LocalDate,
    loaded: Boolean,
    selectedLotId: String?,
    onSelect: (String?) -> Unit,
    onStep: (com.eyadmkv.pantryloop.domain.InventoryEntry, Double) -> Unit,
    onOpenItemRoute: (com.eyadmkv.pantryloop.domain.InventoryEntry) -> Unit,
    onAddItem: () -> Unit,
    transition: RowTransitionScope?,
    filterHolder: InventoryFilterHolder =
        com.eyadmkv.pantryloop.ui.rememberInventoryFilterHolder(),
    locations: List<com.eyadmkv.pantryloop.data.StorageLocationEntity> = emptyList(),
    detail: @Composable (com.eyadmkv.pantryloop.domain.InventoryEntry) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val selected = entries.firstOrNull { it.lotId == selectedLotId }
        val layout = inventoryLayout(widthDp = windowWidthDp, hasSelection = selected != null)
        val list: @Composable (Modifier) -> Unit = { listModifier ->
            InventoryScreen(
                onStep = onStep,
                entries = entries,
                categories = categories,
                prefs = prefs,
                today = today,
                onOpenItem = {
                    if (layout == InventoryLayout.LIST_AND_DETAIL) {
                        onSelect(it.lotId)
                    } else if (windowWidthDp >= TWO_PANE_MIN_WIDTH_DP) {
                        onSelect(it.lotId)
                    } else {
                        onOpenItemRoute(it)
                    }
                },
                onAddItem = onAddItem,
                locations = locations,
                filterHolder = filterHolder,
                loaded = loaded,
                transition = transition,
                modifier = listModifier,
            )
        }
        if (layout == InventoryLayout.LIST_AND_DETAIL && selected != null) {
            androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxSize()) {
                list(Modifier.weight(1f).fillMaxHeight())
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(com.eyadmkv.pantryloop.ui.theme.LocalPantryColors.current.separator),
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    detail(selected)
                }
            }
        } else {
            list(Modifier.fillMaxSize())
        }
    }
}
