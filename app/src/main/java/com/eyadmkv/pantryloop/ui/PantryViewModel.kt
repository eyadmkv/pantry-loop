package com.eyadmkv.pantryloop.ui

import kotlinx.coroutines.flow.map
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eyadmkv.pantryloop.PantryApplication
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.AppLanguage
import com.eyadmkv.pantryloop.data.AppTheme
import com.eyadmkv.pantryloop.data.BackupCodec
import com.eyadmkv.pantryloop.data.BackupSnapshot
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.InventoryRepository
import com.eyadmkv.pantryloop.data.OffResult
import com.eyadmkv.pantryloop.data.OpenFoodFactsClient
import com.eyadmkv.pantryloop.data.PreferencesStore
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.FoodSummary
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementRecord
import com.eyadmkv.pantryloop.domain.ShoppingGenerator
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.ShoppingList
import com.eyadmkv.pantryloop.domain.ShoppingNeed
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.reminders.ExpiryReminders
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class UiMessage(val text: String, val undoLabel: String? = null, val undo: (() -> Unit)? = null)

/** One view model for the whole app. The screens are small and share the same data. */
@OptIn(ExperimentalCoroutinesApi::class)
class PantryViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as PantryApplication).container
    private val repo: InventoryRepository = container.repository
    private val prefsStore: PreferencesStore = container.prefs
    private val off: OpenFoodFactsClient = container.openFoodFacts

    val entries: StateFlow<List<InventoryEntry>> =
        repo.observeInventory().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Discards since the first of this month (DEC-043). The month is worked out when
     * the app opens, which is when a person looks at Home; an app left open across
     * midnight on the 1st keeps counting the old month until it is opened again.
     */
    private val monthStart: Long = java.time.LocalDate.now()
        .withDayOfMonth(1)
        .atStartOfDay(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val waste: StateFlow<com.eyadmkv.pantryloop.domain.WasteSummary> =
        repo.observeWasteSince(monthStart)
            .map { com.eyadmkv.pantryloop.domain.summariseWaste(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                com.eyadmkv.pantryloop.domain.WasteSummary(),
            )

    val foods: StateFlow<List<FoodSummary>> =
        repo.observeFoods().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val locations: StateFlow<List<StorageLocationEntity>> =
        repo.observeLocations().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val workspaces: StateFlow<List<com.eyadmkv.pantryloop.data.WorkspaceEntity>> =
        repo.observeWorkspaces().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories: StateFlow<List<CategoryEntity>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lists: StateFlow<List<ShoppingList>> =
        repo.observeLists().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val prefs: StateFlow<UserPrefs> =
        prefsStore.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, UserPrefs())

    private val _selectedListId = MutableStateFlow(InventoryRepository.DEFAULT_LIST_ID)
    val selectedListId: StateFlow<String> = _selectedListId.asStateFlow()

    val shoppingItems: StateFlow<List<ShoppingItem>> = _selectedListId
        .flatMapLatest { listId -> repo.observeShopping(listId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val needs: StateFlow<List<ShoppingNeed>> =
        combine(foods, shoppingItems) { foodList: List<FoodSummary>, items: List<ShoppingItem> ->
            val onList = items.filter { !it.isChecked }.map { it.name.trim().lowercase() }.toSet()
            ShoppingGenerator.needs(foodList).filter { it.name.trim().lowercase() !in onList }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * True once the first inventory read has come back. The screens use it to
     * show skeleton rows only while a read is genuinely in flight; there is no
     * timer and no minimum display time, so a fast local read shows nothing.
     */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeInventory().first()
            _loaded.value = true
        }
    }

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    fun notify(message: UiMessage) {
        _message.value = message
    }

    fun movementFlow(lotId: String) = repo.observeMovements(lotId)

    // ---------- inventory actions ----------

    fun addItem(
        name: String,
        trackingMode: TrackingMode,
        quantity: Double?,
        unit: MeasureUnit?,
        stockState: StockState?,
        expiryDate: LocalDate?,
        locationId: String?,
        notes: String?,
        lowThreshold: Double?,
        categoryId: String?,
        isLeftover: Boolean = false,
        madeOn: java.time.LocalDate? = null,
        shelfLifeDays: Int? = null,
        barcode: String?,
        onDone: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val lotId = repo.addItem(
                name = name,
                trackingMode = trackingMode,
                quantity = quantity,
                unit = unit,
                stockState = stockState,
                expiryDate = expiryDate,
                locationId = locationId,
                notes = notes,
                lowThreshold = lowThreshold,
                categoryId = categoryId,
                source = if (isLeftover) {
                    com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER
                } else {
                    com.eyadmkv.pantryloop.domain.LotSource.PURCHASE
                },
                madeOn = madeOn,
                shelfLifeDays = shelfLifeDays,
                openFoodFactsBarcode = barcode,
            )
            scheduleReminder(lotId, name, expiryDate)
            _message.value = UiMessage(getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.saved_item, name))
            onDone(lotId)
        }
    }

    fun editItem(
        lotId: String,
        name: String,
        quantity: Double?,
        unit: MeasureUnit?,
        stockState: StockState?,
        expiryDate: LocalDate?,
        locationId: String?,
        notes: String?,
        categoryId: String?,
        madeOn: java.time.LocalDate? = null,
        shelfLifeDays: Int? = null,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            repo.editItem(lotId, name, quantity, unit, stockState, expiryDate, locationId, notes, categoryId, madeOn, shelfLifeDays)
            scheduleReminder(lotId, name, expiryDate)
            _message.value = UiMessage(getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.saved_item, name))
            onDone()
        }
    }

    /** Set or clear an item's expiry from the item screen, without a trip through Edit. */
    fun setExpiry(entry: InventoryEntry, date: LocalDate?) {
        viewModelScope.launch {
            repo.editItem(
                lotId = entry.lotId,
                name = entry.name,
                quantity = entry.quantity,
                unit = entry.unit,
                stockState = entry.stockState,
                expiryDate = date,
                locationId = entry.locationId,
                notes = entry.notes,
                categoryId = entry.categoryId,
            )
            scheduleReminder(entry.lotId, entry.name, date)
        }
    }

    fun markUsedUp(entry: InventoryEntry) {
        val previousQuantity = entry.quantity
        val previousState = entry.stockState
        viewModelScope.launch {
            val movementId = repo.markUsedUp(entry.lotId)
            _message.value = UiMessage(
                text = getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.marked_used_up, entry.name),
                undoLabel = getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.undo),
                undo = {
                    viewModelScope.launch {
                        if (entry.trackingMode == TrackingMode.QUANTITY && previousQuantity != null) {
                            repo.adjustTo(
                                lotId = entry.lotId,
                                newQuantity = previousQuantity,
                                note = "undo used up",
                                reversesMovementId = movementId,
                            )
                        } else if (previousState != null) {
                            repo.setStockState(entry.lotId, previousState)
                        }
                    }
                },
            )
        }
    }

    fun consumeOne(entry: InventoryEntry) {
        viewModelScope.launch {
            if (entry.trackingMode == TrackingMode.QUANTITY) {
                repo.consume(entry.lotId, 1.0)
            } else {
                val next = when (entry.stockState) {
                    StockState.PLENTY -> StockState.LOW
                    StockState.LOW -> StockState.OUT
                    else -> StockState.OUT
                }
                repo.setStockState(entry.lotId, next)
            }
        }
    }

    /**
     * One press of the row stepper. A negative step consumes, a positive step adds
     * stock; both are recorded as movements, never as a silent overwrite.
     */
    fun stepQuantity(entry: InventoryEntry, delta: Double) {
        viewModelScope.launch {
            if (entry.trackingMode != TrackingMode.QUANTITY) return@launch
            if (delta < 0) {
                repo.consume(entry.lotId, -delta)
            } else {
                repo.addStock(entry.lotId, delta)
            }
        }
    }

    /** Consume a typed amount. The screen validates first; this is the write. */
    fun consumeAmount(entry: InventoryEntry, amount: Double) {
        viewModelScope.launch { repo.consumeExact(entry.lotId, amount) }
    }

    fun setStockState(entry: InventoryEntry, state: StockState) {
        viewModelScope.launch { repo.setStockState(entry.lotId, state) }
    }

    fun transfer(entry: InventoryEntry, toLocationId: String?) {
        viewModelScope.launch {
            repo.transfer(entry.lotId, toLocationId)
            _message.value = UiMessage(
                getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.moved_item, entry.name),
            )
        }
    }

    fun deleteLot(entry: InventoryEntry) {
        viewModelScope.launch {
            val movementId = repo.deleteLot(entry.lotId)
            ExpiryReminders.cancel(getApplication(), entry.lotId)
            _message.value = UiMessage(
                text = getApplication<Application>().getString(
                    com.eyadmkv.pantryloop.R.string.deleted_item,
                    entry.name,
                ),
                undoLabel = getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.undo),
                undo = {
                    viewModelScope.launch {
                        repo.restoreLot(entry.lotId, movementId)
                        _message.value = UiMessage(
                            getApplication<Application>().getString(
                                com.eyadmkv.pantryloop.R.string.restored_item,
                                entry.name,
                            ),
                        )
                    }
                },
            )
        }
    }

    fun recordWaste(entry: InventoryEntry, amount: Double) {
        viewModelScope.launch {
            val ok = repo.recordWaste(entry.lotId, amount)
            val app = getApplication<Application>()
            _message.value = UiMessage(
                text = app.getString(
                    if (ok) com.eyadmkv.pantryloop.R.string.waste_recorded else com.eyadmkv.pantryloop.R.string.consume_over,
                    if (ok) {
                        InventoryEntry.formatQuantity(amount) + " " + (entry.unit?.code ?: "")
                    } else {
                        InventoryEntry.formatQuantity(entry.quantity ?: 0.0) + " " + (entry.unit?.code ?: "")
                    },
                ),
            )
        }
    }

    /** Set the stock to a counted amount. Returns false when the count is refused. */
    fun adjustTo(entry: InventoryEntry, newQuantity: Double) {
        viewModelScope.launch {
            val ok = repo.adjustTo(entry.lotId, newQuantity)
            _message.value = UiMessage(
                getApplication<Application>().getString(
                    if (ok) com.eyadmkv.pantryloop.R.string.adjusted_to else com.eyadmkv.pantryloop.R.string.adjust_invalid,
                    InventoryEntry.formatQuantity(newQuantity),
                ),
            )
        }
    }

    fun addToShopping(entry: InventoryEntry) {
        viewModelScope.launch {
            val added = repo.addToShopping(_selectedListId.value, entry.name, entry.quantity, entry.unit, entry.foodId)
            _message.value = UiMessage(
                getApplication<Application>().getString(
                    if (added) com.eyadmkv.pantryloop.R.string.added_to_shopping else com.eyadmkv.pantryloop.R.string.already_on_list,
                    entry.name,
                ),
            )
        }
    }

    // ---------- shopping actions ----------

    fun selectList(listId: String) {
        _selectedListId.value = listId
    }

    fun createList(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repo.createList(name)
            _selectedListId.value = id
            _message.value = UiMessage(
                getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.list_created, name.trim()),
            )
        }
    }

    fun renameList(listId: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.renameList(listId, name)
            _message.value = UiMessage(
                getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.list_renamed, name.trim()),
            )
        }
    }

    fun addShoppingItem(name: String, quantity: Double? = null, unit: MeasureUnit? = null) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.addToShopping(_selectedListId.value, name, quantity, unit) }
    }

    fun addAllNeeds() {
        val current = needs.value
        viewModelScope.launch {
            repo.addNeeds(_selectedListId.value, current)
            _message.value = UiMessage(
                getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.added_needs, current.size),
            )
        }
    }

    fun addNeed(need: ShoppingNeed) {
        viewModelScope.launch { repo.addToShopping(_selectedListId.value, need.name, need.quantity, need.unit, need.foodId) }
    }

    fun toggleChecked(item: ShoppingItem) {
        viewModelScope.launch { repo.toggleChecked(item.id) }
    }

    /** Editing a list entry. No confirmation toast: the row itself is the confirmation. */
    fun editShoppingItem(item: ShoppingItem, name: String, quantity: Double?, unit: MeasureUnit?) {
        viewModelScope.launch {
            repo.editShoppingItem(item.id, name, quantity, unit)
        }
    }

    fun removeShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            if (!repo.removeShoppingItem(item.id)) return@launch
            val app = getApplication<Application>()
            _message.value = UiMessage(
                text = app.getString(com.eyadmkv.pantryloop.R.string.removed_from_list, item.name),
                undoLabel = app.getString(com.eyadmkv.pantryloop.R.string.undo),
                undo = {
                    viewModelScope.launch {
                        repo.restoreShoppingItem(item.id)
                        _message.value = UiMessage(
                            app.getString(com.eyadmkv.pantryloop.R.string.restored_item, item.name),
                        )
                    }
                },
            )
        }
    }

    /**
     * Clear purchased, with a way back. The items are soft-deleted, so undo puts
     * the same rows back rather than making the reader re-add them by hand.
     */
    fun clearChecked() {
        val app = getApplication<Application>()
        val listId = _selectedListId.value
        viewModelScope.launch {
            val ids = repo.clearChecked(listId)
            if (ids.isEmpty()) return@launch
            _message.value = UiMessage(
                text = app.resources.getQuantityString(
                    com.eyadmkv.pantryloop.R.plurals.shopping_cleared,
                    ids.size,
                    ids.size,
                ),
                undoLabel = app.getString(com.eyadmkv.pantryloop.R.string.undo),
                undo = {
                    viewModelScope.launch {
                        ids.forEach { repo.restoreShoppingItem(it) }
                    }
                },
            )
        }
    }

    fun convertToInventory(item: ShoppingItem, locationId: String?) {
        viewModelScope.launch {
            repo.convertToInventory(item.id, locationId)
            _message.value = UiMessage(
                getApplication<Application>().getString(com.eyadmkv.pantryloop.R.string.added_to_inventory, item.name),
            )
        }
    }

    // ---------- settings ----------

    fun setLanguage(language: AppLanguage) = viewModelScope.launch { prefsStore.setLanguage(language) }
    fun setTheme(theme: AppTheme) = viewModelScope.launch { prefsStore.setTheme(theme) }
    fun setWindowDays(days: Int) = viewModelScope.launch { prefsStore.setWindowDays(days) }

    /**
     * A place's own window, or null to send it back to inheriting the one in
     * settings (DEC-042). Every reminder for a lot in that place is rescheduled,
     * because the window is what decides when they fire.
     */
    fun setPlaceWindow(placeId: String, days: Int?) {
        viewModelScope.launch {
            if (repo.setLocationWindow(placeId, days)) {
                rescheduleReminders()
            }
        }
    }

    /** Turning this off silences the gate and the notice: no request is made at all. */
    fun setCheckForUpdates(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setCheckForUpdates(enabled) }
    }

    fun setReminders(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setRemindersEnabled(enabled)
            val context = getApplication<Application>()
            if (enabled) {
                ExpiryReminders.scheduleAll(context, entries.value, prefs.value.windowDays)
            } else {
                ExpiryReminders.cancelAll(context)
            }
        }
    }

    private fun scheduleReminder(lotId: String, name: String, expiryDate: LocalDate?) {
        val current = prefs.value
        if (!current.remindersEnabled) return
        // The lot's own place decides the window; settings is the fallback (DEC-042).
        val window = entries.value.firstOrNull { it.lotId == lotId }
            ?.effectiveWindow(current.windowDays)
            ?: current.windowDays
        ExpiryReminders.schedule(getApplication(), lotId, name, expiryDate, window)
    }

    // ---------- backup ----------

    fun exportJson(onReady: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { BackupCodec.encode(repo.snapshot()) }
                .onSuccess { onReady(it) }
                .onFailure { onError(it.message ?: "export failed") }
        }
    }

    /**
     * What the last restore replaced, kept in memory so it can be put back. Null
     * when there is nothing to undo, which is also what tells the screen whether
     * to offer it.
     */
    private var replacedByRestore: BackupSnapshot? = null

    /**
     * Replace everything with the contents of a backup file. The state the restore
     * displaced is kept until the next restore or until the process ends, so the
     * undo bar has something real to put back rather than a promise.
     */
    fun restoreJson(json: String, onDone: (BackupCodec.Counts) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val snapshot = BackupCodec.decode(json)
                val displaced = repo.snapshot()
                repo.replaceAll(snapshot)
                replacedByRestore = displaced
                rescheduleReminders()
                BackupCodec.countsOf(snapshot)
            }.onSuccess(onDone)
                .onFailure { onError(it.message ?: "restore failed") }
        }
    }

    fun undoRestore(onDone: () -> Unit, onError: (String) -> Unit) {
        val displaced = replacedByRestore ?: return
        viewModelScope.launch {
            runCatching {
                repo.replaceAll(displaced)
                replacedByRestore = null
                rescheduleReminders()
            }.onSuccess { onDone() }
                .onFailure { onError(it.message ?: "undo failed") }
        }
    }

    /**
     * A restore replaces the lots, so every reminder scheduled against the old ones
     * points at a lot that no longer exists. Cancel them and schedule from what is
     * in the database now.
     */
    private suspend fun rescheduleReminders() {
        val context = getApplication<Application>()
        val current = prefs.value
        ExpiryReminders.cancelAll(context)
        if (current.remindersEnabled) {
            ExpiryReminders.scheduleAll(context, repo.observeInventory().first(), current.windowDays)
        }
    }

    // ---------- barcode ----------

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    fun lookupBarcode(barcode: String) {
        _scanState.value = ScanUiState.Looking
        viewModelScope.launch {
            _scanState.value = when (val result = off.lookup(barcode)) {
                is OffResult.Found -> ScanUiState.Found(result.product.name, result.product.brand, barcode)
                OffResult.NotFound -> ScanUiState.NotFound(barcode)
                is OffResult.Failed -> if (result.reason == "offline") {
                    ScanUiState.Offline(barcode)
                } else {
                    ScanUiState.Error(barcode)
                }
            }
        }
    }

    fun resetScan() {
        _scanState.value = ScanUiState.Idle
    }

    // ---------- places and categories the person defines ----------

    /** A new place. A blank or duplicate name comes back as false so the sheet can say so. */
    fun createPlace(name: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val id = repo.createLocation(name)
            if (id != null) {
                _message.value = UiMessage(
                    getApplication<Application>().getString(R.string.manage_added, name.trim()),
                )
            }
            onResult(id != null)
        }
    }

    fun renamePlace(id: String, name: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.renameLocation(id, name)
            if (ok) {
                _message.value = UiMessage(
                    getApplication<Application>().getString(R.string.manage_renamed, name.trim()),
                )
            }
            onResult(ok)
        }
    }

    /**
     * Archiving takes the place away and leaves its lots where they are, with no
     * place. The undo brings the place back; the lots it unfiled stay unfiled,
     * because guessing where they were is worse than asking.
     */
    fun archivePlace(id: String, label: String, itemCount: Int) {
        viewModelScope.launch {
            if (!repo.archiveLocation(id)) return@launch
            val app = getApplication<Application>()
            val text = if (itemCount == 0) {
                app.getString(R.string.place_archived_empty, label)
            } else {
                app.resources.getQuantityString(R.plurals.place_archived, itemCount, label, itemCount)
            }
            _message.value = UiMessage(
                text = text,
                undoLabel = getApplication<Application>().getString(R.string.undo),
                undo = { viewModelScope.launch { repo.restoreLocation(id) } },
            )
        }
    }

    fun createCategory(name: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val id = repo.createCategory(name)
            if (id != null) {
                _message.value = UiMessage(
                    getApplication<Application>().getString(R.string.manage_added, name.trim()),
                )
            }
            onResult(id != null)
        }
    }

    fun renameCategory(id: String, name: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repo.renameCategory(id, name)
            if (ok) {
                _message.value = UiMessage(
                    getApplication<Application>().getString(R.string.manage_renamed, name.trim()),
                )
            }
            onResult(ok)
        }
    }

    fun archiveCategory(id: String, label: String, itemCount: Int) {
        viewModelScope.launch {
            if (!repo.archiveCategory(id)) return@launch
            _message.value = UiMessage(
                text = getApplication<Application>().getString(R.string.category_archived, label),
                undoLabel = getApplication<Application>().getString(R.string.undo),
                undo = { viewModelScope.launch { repo.restoreCategory(id) } },
            )
        }
    }
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Looking : ScanUiState
    data class Found(val name: String, val brand: String?, val barcode: String) : ScanUiState
    data class NotFound(val barcode: String) : ScanUiState
    data class Error(val barcode: String) : ScanUiState

    /** No connection: nothing is broken, the lookup just needs the internet. */
    data class Offline(val barcode: String) : ScanUiState
}
