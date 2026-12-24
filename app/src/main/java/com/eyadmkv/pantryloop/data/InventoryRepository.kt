package com.eyadmkv.pantryloop.data

import androidx.room.withTransaction
import com.eyadmkv.pantryloop.domain.FoodSummary
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.MovementRecord
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.ShoppingList
import com.eyadmkv.pantryloop.domain.ShoppingNeed
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/**
 * All writes to the local database go through here, so the rules that matter
 * (a used-up lot is not a deleted lot, movements are append-only, a consume
 * cannot go below zero, a move is recorded rather than silently applied) hold
 * in one place.
 */
class InventoryRepository(
    private val db: AppDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val categories = db.categoryDao()
    private val foods = db.foodDao()
    private val lots = db.lotDao()
    private val movements = db.movementDao()
    private val locations = db.locationDao()
    private val shopping = db.shoppingDao()

    val database: AppDatabase get() = db

    // ---------- reads ----------

    fun observeInventory(): Flow<List<InventoryEntry>> =
        lots.observeInventory().map { rows -> rows.map { it.toEntry() } }

    fun observeFoods(): Flow<List<FoodSummary>> =
        lots.observeFoodStock().map { rows -> rows.map { it.toSummary() } }

    fun observeCategories(): Flow<List<CategoryEntity>> = categories.observeAll()

    fun observeLists(): Flow<List<ShoppingList>> =
        shopping.observeLists().map { rows -> rows.map { ShoppingList(it.id, it.name) } }

    fun observeShopping(listId: String): Flow<List<ShoppingItem>> =
        shopping.observeItems(listId).map { rows -> rows.map { it.toItem() } }

    fun observeMovements(lotId: String): Flow<List<MovementRecord>> =
        movements.observeForLot(lotId).map { rows -> rows.map { it.toRecord() } }

    fun observeLocations(): Flow<List<StorageLocationEntity>> = locations.observeAll()

    // ---------- seed ----------

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (categories.count() == 0) {
                categories.upsertAll(
                    listOf("produce", "dairy", "grains", "protein", "frozen", "other")
                        .mapIndexed { index, key ->
                            CategoryEntity(id = "cat-$key", key = key, sortOrder = index)
                        },
                )
            }
            if (locations.count() == 0) {
                locations.upsertAll(
                    listOf(
                        StorageLocationEntity(id = "loc-pantry", key = "pantry", sortOrder = 0),
                        StorageLocationEntity(id = "loc-fridge", key = "fridge", sortOrder = 1),
                        StorageLocationEntity(id = "loc-freezer", key = "freezer", sortOrder = 2),
                    ),
                )
            }
            if (shopping.defaultList() == null) {
                val now = clock()
                shopping.upsertList(
                    ShoppingListEntity(
                        id = DEFAULT_LIST_ID,
                        name = "Shopping",
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }
        }
    }

    // ---------- inventory writes ----------

    /** Adds a food definition (reused when the name already exists) and one physical lot. */
    suspend fun addItem(
        name: String,
        trackingMode: TrackingMode,
        quantity: Double?,
        unit: MeasureUnit?,
        stockState: StockState?,
        expiryDate: LocalDate?,
        locationId: String?,
        notes: String? = null,
        lowThreshold: Double? = null,
        categoryId: String? = null,
        source: com.eyadmkv.pantryloop.domain.LotSource = com.eyadmkv.pantryloop.domain.LotSource.PURCHASE,
        openFoodFactsBarcode: String? = null,
    ): String = db.withTransaction {
        val now = clock()
        val normalized = normalize(name)
        val existing = foods.byNormalizedName(normalized)
        val foodId = existing?.id ?: UUID.randomUUID().toString()
        foods.upsert(
            FoodEntity(
                id = foodId,
                name = name.trim(),
                normalizedName = normalized,
                defaultUnit = unit?.code ?: existing?.defaultUnit,
                trackingMode = trackingMode.name,
                lowThreshold = lowThreshold ?: existing?.lowThreshold,
                categoryId = categoryId ?: existing?.categoryId,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
        val lotId = UUID.randomUUID().toString()
        lots.upsert(
            InventoryLotEntity(
                id = lotId,
                foodId = foodId,
                locationId = locationId,
                quantity = if (trackingMode == TrackingMode.QUANTITY) quantity else null,
                unit = if (trackingMode == TrackingMode.QUANTITY) unit?.code else null,
                stockState = if (trackingMode == TrackingMode.STOCK_STATE) (stockState ?: StockState.PLENTY).name else null,
                expiryDate = expiryDate?.toString(),
                source = source.name,
                notes = notes,
                createdAt = now,
                updatedAt = now,
            ),
        )
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.PURCHASE.name,
                quantityDelta = if (trackingMode == TrackingMode.QUANTITY) (quantity ?: 0.0) else 0.0,
                unit = unit?.code,
                note = openFoodFactsBarcode?.let { "Open Food Facts $it" },
                occurredAt = now,
            ),
        )
        lotId
    }

    suspend fun editItem(
        lotId: String,
        name: String,
        quantity: Double?,
        unit: MeasureUnit?,
        stockState: StockState?,
        expiryDate: LocalDate?,
        locationId: String?,
        notes: String?,
        categoryId: String?,
    ) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val food = foods.byId(lot.foodId) ?: return@withTransaction
        val now = clock()
        foods.upsert(
            food.copy(
                name = name.trim(),
                normalizedName = normalize(name),
                defaultUnit = unit?.code ?: food.defaultUnit,
                categoryId = categoryId,
                updatedAt = now,
            ),
        )
        val tracking = TrackingMode.valueOf(food.trackingMode)
        if (tracking == TrackingMode.QUANTITY) {
            val old = lot.quantity ?: 0.0
            val new = quantity ?: old
            if (new != old) {
                movements.insert(
                    InventoryMovementEntity(
                        id = UUID.randomUUID().toString(),
                        lotId = lotId,
                        kind = MovementKind.ADJUSTMENT.name,
                        quantityDelta = new - old,
                        unit = (unit?.code ?: lot.unit),
                        occurredAt = now,
                    ),
                )
            }
            lots.upsert(
                lot.copy(
                    quantity = new,
                    unit = unit?.code,
                    expiryDate = expiryDate?.toString(),
                    locationId = locationId,
                    notes = notes,
                    updatedAt = now,
                ),
            )
        } else {
            val newState = stockState ?: StockState.valueOf(lot.stockState ?: StockState.PLENTY.name)
            val oldState = StockState.valueOf(lot.stockState ?: StockState.PLENTY.name)
            if (newState != oldState) {
                movements.insert(
                    InventoryMovementEntity(
                        id = UUID.randomUUID().toString(),
                        lotId = lotId,
                        kind = MovementKind.ADJUSTMENT.name,
                        quantityDelta = 0.0,
                        fromState = oldState.name,
                        toState = newState.name,
                        occurredAt = now,
                    ),
                )
            }
            lots.upsert(
                lot.copy(
                    stockState = newState.name,
                    expiryDate = expiryDate?.toString(),
                    locationId = locationId,
                    notes = notes,
                    updatedAt = now,
                ),
            )
        }
    }

    /**
     * Moves a lot to another location and records it as a transfer movement, so the
     * move shows up in the item's history instead of looking like an edit.
     */
    suspend fun transfer(lotId: String, toLocationId: String?) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        if (lot.locationId == toLocationId) return@withTransaction
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.TRANSFER.name,
                quantityDelta = 0.0,
                unit = lot.unit,
                fromLocationId = lot.locationId,
                toLocationId = toLocationId,
                occurredAt = now,
            ),
        )
        lots.setLocation(lotId, toLocationId, now)
    }

    suspend fun setCategory(foodId: String, categoryId: String?) {
        foods.setCategory(foodId, categoryId, clock())
    }

    /**
     * "Used up" is not deletion. A quantity lot goes to zero and keeps its row and
     * history; a stock-state lot goes to Out. The item still appears in the list as
     * something to buy again.
     */
    suspend fun markUsedUp(lotId: String) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val food = foods.byId(lot.foodId) ?: return@withTransaction
        val now = clock()
        when (TrackingMode.valueOf(food.trackingMode)) {
            TrackingMode.QUANTITY -> {
                val remaining = lot.quantity ?: 0.0
                if (remaining > 0.0) {
                    movements.insert(
                        InventoryMovementEntity(
                            id = UUID.randomUUID().toString(),
                            lotId = lotId,
                            kind = MovementKind.CONSUME.name,
                            quantityDelta = -remaining,
                            unit = lot.unit,
                            occurredAt = now,
                        ),
                    )
                }
                lots.upsert(lot.copy(quantity = 0.0, updatedAt = now))
            }
            TrackingMode.STOCK_STATE -> {
                val current = StockState.valueOf(lot.stockState ?: StockState.PLENTY.name)
                if (current != StockState.OUT) {
                    movements.insert(
                        InventoryMovementEntity(
                            id = UUID.randomUUID().toString(),
                            lotId = lotId,
                            kind = MovementKind.CONSUME.name,
                            quantityDelta = 0.0,
                            fromState = current.name,
                            toState = StockState.OUT.name,
                            occurredAt = now,
                        ),
                    )
                }
                lots.upsert(lot.copy(stockState = StockState.OUT.name, updatedAt = now))
            }
        }
    }

    suspend fun consume(lotId: String, amount: Double) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val available = lot.quantity ?: 0.0
        val actual = amount.coerceIn(0.0, available)
        if (actual <= 0.0) return@withTransaction
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.CONSUME.name,
                quantityDelta = -actual,
                unit = lot.unit,
                occurredAt = now,
            ),
        )
        lots.upsert(lot.copy(quantity = available - actual, updatedAt = now))
    }

    suspend fun waste(lotId: String, amount: Double) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val available = lot.quantity ?: 0.0
        val actual = amount.coerceIn(0.0, available)
        if (actual <= 0.0) return@withTransaction
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.WASTE.name,
                quantityDelta = -actual,
                unit = lot.unit,
                occurredAt = now,
            ),
        )
        lots.upsert(lot.copy(quantity = available - actual, updatedAt = now))
    }

    /** Restores a quantity after an undo. Records a compensating adjustment. */
    suspend fun setQuantityDirect(lotId: String, quantity: Double) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val old = lot.quantity ?: 0.0
        val now = clock()
        if (old != quantity) {
            movements.insert(
                InventoryMovementEntity(
                    id = UUID.randomUUID().toString(),
                    lotId = lotId,
                    kind = MovementKind.ADJUSTMENT.name,
                    quantityDelta = quantity - old,
                    unit = lot.unit,
                    occurredAt = now,
                ),
            )
        }
        lots.upsert(lot.copy(quantity = quantity, updatedAt = now))
    }

    suspend fun setStockState(lotId: String, state: StockState) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val current = StockState.valueOf(lot.stockState ?: StockState.PLENTY.name)
        if (current == state) return@withTransaction
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.ADJUSTMENT.name,
                quantityDelta = 0.0,
                fromState = current.name,
                toState = state.name,
                occurredAt = now,
            ),
        )
        lots.upsert(lot.copy(stockState = state.name, updatedAt = now))
    }

    /** Deletion is a tombstone: the row leaves every list, its history stays. */
    suspend fun deleteLot(lotId: String) = db.withTransaction {
        lots.softDelete(lotId, clock())
    }

    suspend fun deleteFood(foodId: String) = db.withTransaction {
        val now = clock()
        foods.softDelete(foodId, now)
        lots.activeForFood(foodId).forEach { lots.softDelete(it.id, now) }
    }

    // ---------- shopping ----------

    suspend fun createList(name: String): String = db.withTransaction {
        val now = clock()
        val id = UUID.randomUUID().toString()
        shopping.upsertList(
            ShoppingListEntity(id = id, name = name.trim(), createdAt = now, updatedAt = now),
        )
        id
    }

    suspend fun renameList(listId: String, name: String) {
        if (name.isBlank()) return
        shopping.renameList(listId, name.trim(), clock())
    }

    suspend fun addToShopping(
        listId: String,
        name: String,
        quantity: Double? = null,
        unit: MeasureUnit? = null,
        foodId: String? = null,
    ): Boolean = db.withTransaction {
        val normalized = normalize(name)
        val existing = shopping.allItems().filter { it.listId == listId && it.deletedAt == null && normalize(it.name) == normalized }
        if (existing.isNotEmpty()) {
            // Already there: update quantity if we learned something, never duplicate.
            val target = existing.first()
            shopping.updateItem(
                id = target.id,
                name = name.trim(),
                quantity = quantity ?: target.quantity,
                unit = unit?.code ?: target.unit,
                at = clock(),
            )
            return@withTransaction true
        }
        val now = clock()
        shopping.upsertItem(
            ShoppingListItemEntity(
                id = UUID.randomUUID().toString(),
                listId = listId,
                name = name.trim(),
                quantity = quantity,
                unit = unit?.code,
                isChecked = false,
                foodId = foodId,
                createdAt = now,
                updatedAt = now,
            ),
        )
        true
    }

    suspend fun addNeeds(listId: String, needs: List<ShoppingNeed>) {
        needs.forEach { addToShopping(listId, it.name, it.quantity, it.unit, it.foodId) }
    }

    suspend fun toggleChecked(itemId: String) = db.withTransaction {
        val item = shopping.itemById(itemId) ?: return@withTransaction
        shopping.setChecked(itemId, !item.isChecked, clock())
    }

    suspend fun removeShoppingItem(itemId: String) {
        shopping.softDeleteItem(itemId, clock())
    }

    suspend fun clearChecked(listId: String) {
        shopping.clearChecked(listId)
    }

    /** Explicit conversion of a purchased item into stock. Never automatic. */
    suspend fun convertToInventory(itemId: String, locationId: String?): String? = db.withTransaction {
        val item = shopping.itemById(itemId) ?: return@withTransaction null
        val lotId = addItem(
            name = item.name,
            trackingMode = TrackingMode.QUANTITY,
            quantity = item.quantity ?: 1.0,
            unit = MeasureUnit.fromCode(item.unit) ?: MeasureUnit.PIECE,
            stockState = null,
            expiryDate = null,
            locationId = locationId,
        )
        shopping.softDeleteItem(itemId, clock())
        lotId
    }

    // ---------- backup ----------

    suspend fun snapshot(): BackupSnapshot = BackupSnapshot(
        categories = categories.all(),
        foods = foods.all(),
        lots = lots.all(),
        movements = movements.all(),
        locations = locations.all(),
        lists = shopping.allLists(),
        items = shopping.allItems(),
    )

    suspend fun replaceAll(snapshot: BackupSnapshot) = db.withTransaction {
        shopping.deleteAllItems()
        shopping.deleteAllLists()
        movements.deleteAll()
        lots.deleteAll()
        foods.deleteAll()
        categories.deleteAll()
        locations.deleteAll()
        categories.upsertAll(snapshot.categories)
        foods.upsertAll(snapshot.foods)
        locations.upsertAll(snapshot.locations)
        lots.upsertAll(snapshot.lots)
        movements.insertAll(snapshot.movements)
        shopping.upsertLists(snapshot.lists)
        shopping.upsertItems(snapshot.items)
    }

    // ---------- helpers ----------

    private fun normalize(name: String): String =
        name.trim().lowercase().replace(Regex("\\s+"), " ")

    companion object {
        const val DEFAULT_LIST_ID = "list-shopping"
    }
}

private fun LotWithFood.toEntry(): InventoryEntry = InventoryEntry(
    lotId = lotId,
    foodId = foodId,
    name = name,
    trackingMode = TrackingMode.valueOf(trackingMode),
    quantity = quantity,
    unit = MeasureUnit.fromCode(unit),
    stockState = stockState?.let { StockState.valueOf(it) },
    lowThreshold = lowThreshold,
    expiryDate = expiryDate?.let { LocalDate.parse(it) },
    locationKey = locationKey,
    locationName = locationName,
    categoryId = categoryId,
    source = source?.let {
        runCatching { com.eyadmkv.pantryloop.domain.LotSource.valueOf(it) }
            .getOrDefault(com.eyadmkv.pantryloop.domain.LotSource.PURCHASE)
    } ?: com.eyadmkv.pantryloop.domain.LotSource.PURCHASE,
    categoryKey = categoryKey,
    categoryName = categoryName,
    notes = notes,
    openedAt = openedAt,
)

private fun FoodStockRow.toSummary(): FoodSummary = FoodSummary(
    foodId = foodId,
    name = name,
    trackingMode = TrackingMode.valueOf(trackingMode),
    defaultUnit = MeasureUnit.fromCode(defaultUnit),
    lowThreshold = lowThreshold,
    activeLotCount = activeLotCount,
    totalQuantity = totalQuantity,
    anyOut = anyOut > 0,
    anyLow = anyLow > 0,
    soonestExpiry = soonestExpiry?.let { LocalDate.parse(it) },
)

private fun ShoppingListItemEntity.toItem(): ShoppingItem = ShoppingItem(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = MeasureUnit.fromCode(unit),
    isChecked = isChecked,
    foodId = foodId,
    createdAt = createdAt,
)

private fun InventoryMovementEntity.toRecord(): MovementRecord = MovementRecord(
    id = id,
    lotId = lotId,
    kind = MovementKind.valueOf(kind),
    quantityDelta = quantityDelta,
    unit = MeasureUnit.fromCode(unit),
    fromState = fromState?.let { StockState.valueOf(it) },
    toState = toState?.let { StockState.valueOf(it) },
    fromLocationId = fromLocationId,
    toLocationId = toLocationId,
    note = note,
    occurredAt = occurredAt,
)

/** Raw table dump used by export and restore. */
data class BackupSnapshot(
    val categories: List<CategoryEntity>,
    val foods: List<FoodEntity>,
    val lots: List<InventoryLotEntity>,
    val movements: List<InventoryMovementEntity>,
    val locations: List<StorageLocationEntity>,
    val lists: List<ShoppingListEntity>,
    val items: List<ShoppingListItemEntity>,
)
