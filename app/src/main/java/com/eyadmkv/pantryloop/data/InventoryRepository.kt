package com.eyadmkv.pantryloop.data

import androidx.room.withTransaction
import com.eyadmkv.pantryloop.domain.FoodSummary
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.sameName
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

    /** Every discard since a moment, for the month's count on Home (DEC-043). */
    fun observeWasteSince(since: Long): Flow<List<WasteRow>> = movements.observeWasteSince(since)

    /** The workspaces this device holds. Personal today; a household later (screens.md §7). */
    fun observeWorkspaces(): Flow<List<com.eyadmkv.pantryloop.data.WorkspaceEntity>> =
        db.workspaceDao().observeAll()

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
        madeOn: LocalDate? = null,
        shelfLifeDays: Int? = null,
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
                madeOn = madeOn?.toString(),
                shelfLifeDays = shelfLifeDays,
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
        madeOn: LocalDate? = null,
        shelfLifeDays: Int? = null,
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
                    madeOn = madeOn?.toString(),
                    shelfLifeDays = shelfLifeDays,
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
                    madeOn = madeOn?.toString(),
                    shelfLifeDays = shelfLifeDays,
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
                // Snapshotted, so this movement still says where the jar went even
                // if the place is renamed or archived afterwards.
                fromLocationName = placeName(lot.locationId),
                toLocationName = placeName(toLocationId),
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
    /** Marks a lot used up and returns the movement that emptied it, so undo can link back. */
    suspend fun markUsedUp(lotId: String): String? = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction null
        val food = foods.byId(lot.foodId) ?: return@withTransaction null
        val now = clock()
        var written: String? = null
        when (TrackingMode.valueOf(food.trackingMode)) {
            TrackingMode.QUANTITY -> {
                val remaining = lot.quantity ?: 0.0
                if (remaining > 0.0) {
                    val movementId = UUID.randomUUID().toString()
                    written = movementId
                    movements.insert(
                        InventoryMovementEntity(
                            id = movementId,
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
                    val movementId = UUID.randomUUID().toString()
                    written = movementId
                    movements.insert(
                        InventoryMovementEntity(
                            id = movementId,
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
        written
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

    /**
     * Consumes an exact amount. Returns false when the amount is not positive or
     * exceeds what is there, so the caller can ask the user to correct it instead
     * of quietly clamping the number (user-flows §4).
     */
    /**
     * Record stock thrown away. Same guard as consuming: it can empty a lot but
     * never take it below zero, and it is its own movement kind so the history
     * can tell "we used it" from "we binned it" without guessing from a note.
     */
    suspend fun recordWaste(lotId: String, amount: Double): Boolean = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction false
        val available = lot.quantity ?: 0.0
        if (amount <= 0.0 || amount > available) return@withTransaction false
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.WASTE.name,
                quantityDelta = -amount,
                unit = lot.unit,
                occurredAt = now,
            ),
        )
        lots.upsert(lot.copy(quantity = available - amount, updatedAt = now))
        true
    }

    /**
     * Adjust to a counted amount: the stock becomes [newQuantity], whatever it was.
     * The movement records the difference, so a count that finds more than the app
     * thought is as visible in the history as one that finds less. Zero is allowed
     * (it means the lot is empty); a negative count is refused.
     */
    suspend fun adjustTo(
        lotId: String,
        newQuantity: Double,
        note: String = "counted",
        reversesMovementId: String? = null,
    ): Boolean = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction false
        if (newQuantity < 0.0) return@withTransaction false
        val available = lot.quantity ?: 0.0
        val delta = newQuantity - available
        if (delta == 0.0) return@withTransaction true
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.ADJUSTMENT.name,
                quantityDelta = delta,
                unit = lot.unit,
                note = note,
                occurredAt = now,
                reversesMovementId = reversesMovementId,
            ),
        )
        lots.upsert(lot.copy(quantity = newQuantity, updatedAt = now))
        true
    }

    suspend fun consumeExact(lotId: String, amount: Double): Boolean = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction false
        val available = lot.quantity ?: 0.0
        if (amount <= 0.0 || amount > available) return@withTransaction false
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.CONSUME.name,
                quantityDelta = -amount,
                unit = lot.unit,
                occurredAt = now,
            ),
        )
        lots.upsert(lot.copy(quantity = available - amount, updatedAt = now))
        true
    }

    /** Adds stock to a lot, recorded as a purchase movement. */
    suspend fun addStock(lotId: String, amount: Double) = db.withTransaction {
        if (amount <= 0.0) return@withTransaction
        val lot = lots.byId(lotId) ?: return@withTransaction
        val now = clock()
        movements.insert(
            InventoryMovementEntity(
                id = UUID.randomUUID().toString(),
                lotId = lotId,
                kind = MovementKind.PURCHASE.name,
                quantityDelta = amount,
                unit = lot.unit,
                occurredAt = now,
            ),
        )
        lots.upsert(lot.copy(quantity = (lot.quantity ?: 0.0) + amount, updatedAt = now))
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
    /**
     * Deletes a lot and returns the movement that records the deletion, so the
     * caller can offer an undo that reverses it visibly instead of quietly
     * un-deleting (DEC-025: undo is a compensating movement, not a rewrite).
     */
    suspend fun deleteLot(lotId: String): String? = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction null
        val now = clock()
        val movementId = UUID.randomUUID().toString()
        val quantity = lot.quantity ?: 0.0
        if (quantity > 0.0) {
            movements.insert(
                InventoryMovementEntity(
                    id = movementId,
                    lotId = lotId,
                    kind = MovementKind.ADJUSTMENT.name,
                    quantityDelta = -quantity,
                    unit = lot.unit,
                    note = "deleted",
                    occurredAt = now,
                ),
            )
        }
        lots.softDelete(lotId, now)
        movementId
    }

    /** Undo of a deletion: the lot comes back and a compensating movement records it. */
    suspend fun restoreLot(lotId: String, reversesMovementId: String?) = db.withTransaction {
        val lot = lots.byId(lotId) ?: return@withTransaction
        val now = clock()
        lots.upsert(lot.copy(deletedAt = null, updatedAt = now))
        val quantity = lot.quantity ?: 0.0
        if (quantity > 0.0) {
            movements.insert(
                InventoryMovementEntity(
                    id = UUID.randomUUID().toString(),
                    lotId = lotId,
                    kind = MovementKind.ADJUSTMENT.name,
                    quantityDelta = quantity,
                    unit = lot.unit,
                    note = "undo delete",
                    occurredAt = now,
                    reversesMovementId = reversesMovementId,
                ),
            )
        }
    }

    /**
     * Deletes a food and every lot of it, recording a removal movement per lot
     * and returning them so the caller can offer an undo that reverses each one
     * (DEC-025). The pair is lot id to the removal's movement id.
     */
    suspend fun deleteFood(foodId: String): List<Pair<String, String?>> = db.withTransaction {
        val now = clock()
        val removals = lots.activeForFood(foodId).map { lot ->
            val movementId = UUID.randomUUID().toString()
            val quantity = lot.quantity ?: 0.0
            if (quantity > 0.0) {
                movements.insert(
                    InventoryMovementEntity(
                        id = movementId,
                        lotId = lot.id,
                        kind = MovementKind.ADJUSTMENT.name,
                        quantityDelta = -quantity,
                        unit = lot.unit,
                        note = "deleted",
                        occurredAt = now,
                    ),
                )
            }
            lots.softDelete(lot.id, now)
            lot.id to movementId
        }
        foods.softDelete(foodId, now)
        removals
    }

    /** Undo of a food deletion: the food and its lots come back, each reversal linked. */
    suspend fun restoreFood(foodId: String, removals: List<Pair<String, String?>>) = db.withTransaction {
        val now = clock()
        foods.byId(foodId)?.let { foods.upsert(it.copy(deletedAt = null, updatedAt = now)) }
        removals.forEach { (lotId, movementId) ->
            val lot = lots.byId(lotId) ?: return@forEach
            lots.upsert(lot.copy(deletedAt = null, updatedAt = now))
            val quantity = lot.quantity ?: 0.0
            if (quantity > 0.0) {
                movements.insert(
                    InventoryMovementEntity(
                        id = UUID.randomUUID().toString(),
                        lotId = lotId,
                        kind = MovementKind.ADJUSTMENT.name,
                        quantityDelta = quantity,
                        unit = lot.unit,
                        note = "undo delete",
                        occurredAt = now,
                        reversesMovementId = movementId,
                    ),
                )
            }
        }
    }

    // ---------- places and categories the person defines ----------

    /**
     * Create a place. A blank name is refused, and so is a name that already
     * exists once both are folded, because two identical rooms are a way to lose
     * things rather than a way to organise them.
     */
    suspend fun createLocation(name: String): String? = db.withTransaction {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withTransaction null
        val existing = locations.all().filter { it.deletedAt == null }
        if (existing.any { sameName(it.key ?: "", trimmed) || sameName(it.name ?: "", trimmed) }) {
            return@withTransaction null
        }
        val id = UUID.randomUUID().toString()
        locations.upsert(
            StorageLocationEntity(
                id = id,
                key = null,
                name = trimmed,
                sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1,
            ),
        )
        id
    }

    suspend fun renameLocation(id: String, name: String): Boolean = db.withTransaction {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withTransaction false
        val target = locations.byId(id) ?: return@withTransaction false
        if (target.key != null) return@withTransaction false // seeded places keep their label
        locations.rename(id, trimmed)
        true
    }

    /**
     * A place's own reminder window (DEC-042). Null means it inherits the one in
     * settings, which is where every place starts. Any place may have one, seeded or
     * user-defined: the app does not decide that a garage shelf must not have an
     * opinion, it only declines to guess one for it.
     */
    suspend fun setLocationWindow(id: String, days: Int?): Boolean = db.withTransaction {
        val target = locations.byId(id) ?: return@withTransaction false
        if (target.deletedAt != null) return@withTransaction false
        locations.setWindow(id, days?.coerceIn(1, 365))
        true
    }

    /**
     * Archive a place. The lots in it are moved to "no place" rather than deleted,
     * so nothing is lost and nothing points at a room that no longer exists.
     */
    suspend fun archiveLocation(id: String): Boolean = db.withTransaction {
        val target = locations.byId(id) ?: return@withTransaction false
        if (target.key != null) return@withTransaction false
        val now = clock()
        lots.clearLocation(id, now)
        locations.softDelete(id, now)
        true
    }

    suspend fun createCategory(name: String): String? = db.withTransaction {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withTransaction null
        val existing = categories.all().filter { it.deletedAt == null }
        if (existing.any { sameName(it.key ?: "", trimmed) || sameName(it.name ?: "", trimmed) }) {
            return@withTransaction null
        }
        val id = UUID.randomUUID().toString()
        categories.upsert(
            CategoryEntity(
                id = id,
                key = null,
                name = trimmed,
                sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1,
            ),
        )
        id
    }

    suspend fun renameCategory(id: String, name: String): Boolean = db.withTransaction {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withTransaction false
        val target = categories.byId(id) ?: return@withTransaction false
        if (target.key != null) return@withTransaction false
        categories.rename(id, trimmed)
        true
    }

    /** Archive a category. Foods filed under it keep their row and become unfiled. */
    suspend fun archiveCategory(id: String): Boolean = db.withTransaction {
        val target = categories.byId(id) ?: return@withTransaction false
        if (target.key != null) return@withTransaction false
        val now = clock()
        foods.clearCategory(id, now)
        categories.softDelete(id, now)
        true
    }

    /**
     * Undo of an archive. The place or category comes back, and whatever was
     * unfiled when it was archived stays unfiled: putting things back where they
     * were is a guess the app is not entitled to make.
     */
    suspend fun restoreLocation(id: String): Boolean = db.withTransaction {
        val target = locations.byId(id) ?: return@withTransaction false
        locations.upsert(target.copy(deletedAt = null, version = target.version + 1))
        true
    }

    suspend fun restoreCategory(id: String): Boolean = db.withTransaction {
        val target = categories.byId(id) ?: return@withTransaction false
        categories.upsert(target.copy(deletedAt = null, version = target.version + 1))
        true
    }

    /** The name of a place as the person would say it, for snapshotting. */
    private suspend fun placeName(locationId: String?): String? {
        if (locationId == null) return null
        val row = locations.byId(locationId) ?: return null
        return row.name ?: row.key
    }

    // ---------- outbox ----------

    /** Movements the server has not acknowledged yet, oldest first. */
    suspend fun pendingSync(limit: Int = 200): List<MovementRecord> =
        movements.pendingSync(limit).map { it.toRecord() }

    /** Acknowledge delivery. The rows stay: history is append-only, only the watermark moves. */
    suspend fun markSynced(ids: List<String>) {
        if (ids.isEmpty()) return
        movements.markSynced(ids, clock())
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

    /**
     * Edit one list entry. A blank name is refused rather than saved, because an
     * unnamed row on a shopping list is a row nobody can act on.
     */
    suspend fun editShoppingItem(
        itemId: String,
        name: String,
        quantity: Double?,
        unit: MeasureUnit?,
    ): Boolean = db.withTransaction {
        if (name.isBlank()) return@withTransaction false
        val item = shopping.itemById(itemId) ?: return@withTransaction false
        shopping.updateItem(
            id = itemId,
            name = name.trim(),
            quantity = quantity,
            unit = unit?.code,
            at = clock(),
        )
        true
    }

    suspend fun toggleChecked(itemId: String) = db.withTransaction {
        val item = shopping.itemById(itemId) ?: return@withTransaction
        shopping.setChecked(itemId, !item.isChecked, clock())
    }

    suspend fun removeShoppingItem(itemId: String): Boolean = db.withTransaction {
        val item = shopping.itemById(itemId) ?: return@withTransaction false
        shopping.softDeleteItem(itemId, clock())
        true
    }

    /** Undo of removing a shopping item. Nothing was taken from stock, so no movement. */
    suspend fun restoreShoppingItem(itemId: String) {
        shopping.restoreItem(itemId, clock())
    }

    /**
     * Clearing the purchased list is a soft delete, like every other removal here,
     * so it can be undone. Returns the ids that were cleared, oldest list first.
     */
    suspend fun clearChecked(listId: String): List<String> {
        val ids = shopping.checkedIds(listId)
        val at = clock()
        ids.forEach { shopping.softDeleteItem(it, at) }
        return ids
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
    locationId = locationId,
    placeWindowDays = locationWindowDays,
    categoryId = categoryId,
    source = source?.let {
        runCatching { com.eyadmkv.pantryloop.domain.LotSource.valueOf(it) }
            .getOrDefault(com.eyadmkv.pantryloop.domain.LotSource.PURCHASE)
    } ?: com.eyadmkv.pantryloop.domain.LotSource.PURCHASE,
    madeOn = madeOn?.let { LocalDate.parse(it) },
    shelfLifeDays = shelfLifeDays,
    categoryKey = categoryKey,
    categoryName = categoryName,
    notes = notes,
    openedAt = openedAt,
    createdAt = createdAt,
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
    fromLocationName = fromLocationName,
    toLocationName = toLocationName,
    note = note,
    occurredAt = occurredAt,
    reversesMovementId = reversesMovementId,
    clientMutationId = clientMutationId,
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
