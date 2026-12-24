package com.eyadmkv.pantryloop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.eyadmkv.pantryloop.ui.screens.SettingsScreen
import com.eyadmkv.pantryloop.ui.screens.ShoppingScreen
import java.time.LocalDate

sealed interface Route {
    data object Home : Route
    data object Inventory : Route
    data object Shopping : Route
    data object Settings : Route
    data class Details(val lotId: String) : Route
    data object Add : Route
    data class Edit(val lotId: String) : Route
    data object Scan : Route
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PantryApp(
    vm: PantryViewModel = viewModel(),
) {
    val entries by vm.entries.collectAsStateWithLifecycle()
    val needs by vm.needs.collectAsStateWithLifecycle()
    val shoppingItems by vm.shoppingItems.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }

    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    val current = stack.last()
    val snackbarHost = remember { SnackbarHostState() }
    var addPrefill by remember { mutableStateOf<String?>(null) }
    var addBarcode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message) {
        val m = message ?: return@LaunchedEffect
        val result = snackbarHost.showSnackbar(
            message = m.text,
            actionLabel = m.undoLabel,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) m.undo?.invoke()
        vm.consumeMessage()
    }

    PantryScaffold(
        current = current,
        onNavigate = { route ->
            stack.clear()
            stack.add(route)
        },
        snackbarHostState = snackbarHost,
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
                )

                Route.Inventory -> InventoryScreen(
                    entries = entries,
                    categories = categories,
                    prefs = prefs,
                    today = today,
                    onOpenItem = { stack.add(Route.Details(it.lotId)) },
                    onAddItem = {
                        addPrefill = null
                        addBarcode = null
                        stack.add(Route.Add)
                    },
                    transition = transition,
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
                )

                Route.Settings -> SettingsScreen(
                    prefs = prefs,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onLanguage = { vm.setLanguage(it) },
                    onTheme = { vm.setTheme(it) },
                    onWindowDays = { vm.setWindowDays(it) },
                    onReminders = { enabled -> vm.setReminders(enabled) },
                    exportJson = { onReady, onError -> vm.exportJson(onReady, onError) },
                    restoreJson = { json, onDone, onError -> vm.restoreJson(json, onDone, onError) },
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
                            onDelete = {
                                vm.deleteLot(entry)
                                stack.removeAt(stack.lastIndex)
                            },
                            onAddToShopping = { vm.addToShopping(entry) },
                            onSetState = { vm.setStockState(entry, it) },
                            onMove = { locationId -> vm.transfer(entry, locationId) },
                            transition = transition,
                        )
                    }
                }

                Route.Add -> AddEditScreen(
                    editing = null,
                    initialName = addPrefill ?: "",
                    barcode = addBarcode,
                    locations = locations,
                    categories = categories,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onSave = { name, mode, quantity, unit, state, expiry, locationId, notes, low, categoryId, isLeftover ->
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
                            onSave = { name, _, quantity, unit, state, expiry, locationId, notes, _, categoryId, _ ->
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
                                ) { stack.removeAt(stack.lastIndex) }
                            },
                        )
                    }
                }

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

    // The Scan entry point sits on Inventory as a single action, not a floating button.
    LaunchedEffect(current) {
        if (current is Route.Inventory) {
            // no-op: the scan action is rendered by the screen's add flow
        }
    }
}

/** Convenience for the Add screen's "scan instead" entry, used by the inventory header. */
fun TrackingMode.isQuantity(): Boolean = this == TrackingMode.QUANTITY
