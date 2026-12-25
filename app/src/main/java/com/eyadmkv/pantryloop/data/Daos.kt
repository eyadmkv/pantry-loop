package com.eyadmkv.pantryloop.data

import androidx.room.Dao
import androidx.room.Upsert
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces WHERE deletedAt IS NULL ORDER BY createdAt")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE deletedAt IS NULL ORDER BY createdAt LIMIT 1")
    suspend fun first(): WorkspaceEntity?

    @Upsert
    suspend fun upsert(workspace: WorkspaceEntity)

    @Query("UPDATE workspaces SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: String, name: String, now: Long)
}

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Upsert
    suspend fun upsert(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder")
    suspend fun all(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun byId(id: String): CategoryEntity?

    @Query("UPDATE categories SET name = :name, workspaceId = workspaceId WHERE id = :id")
    suspend fun rename(id: String, name: String)

    @Query("UPDATE categories SET deletedAt = :at, version = version + 1 WHERE id = :id")
    suspend fun softDelete(id: String, at: Long)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface FoodDao {
    /** Upsert, not REPLACE: REPLACE deletes the row first and would cascade into lots. */
    @Upsert
    suspend fun upsert(food: FoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(foods: List<FoodEntity>)

    @Update
    suspend fun update(food: FoodEntity)

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun byId(id: String): FoodEntity?

    @Query("DELETE FROM foods")
    suspend fun deleteAll()

    @Query("SELECT * FROM foods WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE deletedAt IS NULL")
    suspend fun allActive(): List<FoodEntity>

    @Query("SELECT * FROM foods")
    suspend fun all(): List<FoodEntity>

    @Query("SELECT * FROM foods WHERE normalizedName = :normalizedName AND deletedAt IS NULL LIMIT 1")
    suspend fun byNormalizedName(normalizedName: String): FoodEntity?

    @Query("UPDATE foods SET categoryId = :categoryId, updatedAt = :at WHERE id = :id")
    suspend fun setCategory(id: String, categoryId: String?, at: Long)

    @Query("UPDATE foods SET categoryId = NULL, updatedAt = :at WHERE categoryId = :categoryId")
    suspend fun clearCategory(categoryId: String, at: Long)

    @Query("UPDATE foods SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun softDelete(id: String, at: Long)
}

@Dao
interface LotDao {
    @Upsert
    suspend fun upsert(lot: InventoryLotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(lots: List<InventoryLotEntity>)

    @Query("SELECT * FROM lots WHERE id = :id")
    suspend fun byId(id: String): InventoryLotEntity?

    @Query("SELECT * FROM lots WHERE deletedAt IS NULL")
    suspend fun allActive(): List<InventoryLotEntity>

    @Query("SELECT * FROM lots")
    suspend fun all(): List<InventoryLotEntity>

    @Query("DELETE FROM lots")
    suspend fun deleteAll()

    @Query("SELECT * FROM lots WHERE foodId = :foodId AND deletedAt IS NULL ORDER BY expiryDate IS NULL, expiryDate")
    suspend fun activeForFood(foodId: String): List<InventoryLotEntity>

    @Query("UPDATE lots SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun softDelete(id: String, at: Long)

    @Query("UPDATE lots SET locationId = :locationId, updatedAt = :at WHERE id = :id")
    suspend fun setLocation(id: String, locationId: String?, at: Long)

    @Query("UPDATE lots SET locationId = NULL, updatedAt = :at WHERE locationId = :locationId")
    suspend fun clearLocation(locationId: String, at: Long)

    @Query(
        """
        SELECT l.id AS lotId,
               l.foodId AS foodId,
               f.name AS name,
               f.trackingMode AS trackingMode,
               l.quantity AS quantity,
               l.unit AS unit,
               l.stockState AS stockState,
               f.lowThreshold AS lowThreshold,
               l.expiryDate AS expiryDate,
               l.notes AS notes,
               l.source AS source,
               l.madeOn AS madeOn,
               l.shelfLifeDays AS shelfLifeDays,
               l.openedAt AS openedAt,
               l.createdAt AS createdAt,
               l.locationId AS locationId,
               loc.key AS locationKey,
               loc.name AS locationName,
               loc.windowDays AS locationWindowDays,
               f.categoryId AS categoryId,
               cat.key AS categoryKey,
               cat.name AS categoryName
        FROM lots l
        JOIN foods f ON f.id = l.foodId
        LEFT JOIN locations loc ON loc.id = l.locationId
        LEFT JOIN categories cat ON cat.id = f.categoryId
        WHERE l.deletedAt IS NULL AND f.deletedAt IS NULL
        """,
    )
    fun observeInventory(): Flow<List<LotWithFood>>

    @Query(
        """
        SELECT f.id AS foodId,
               f.name AS name,
               f.trackingMode AS trackingMode,
               f.defaultUnit AS defaultUnit,
               f.lowThreshold AS lowThreshold,
               COUNT(l.id) AS activeLotCount,
               SUM(COALESCE(l.quantity, 0)) AS totalQuantity,
               SUM(CASE WHEN l.stockState = 'OUT' OR (l.quantity IS NOT NULL AND l.quantity <= 0) THEN 1 ELSE 0 END) AS anyOut,
               SUM(CASE WHEN l.stockState = 'LOW' THEN 1 ELSE 0 END) AS anyLow,
               MIN(l.expiryDate) AS soonestExpiry
        FROM foods f
        LEFT JOIN lots l ON l.foodId = f.id AND l.deletedAt IS NULL
        WHERE f.deletedAt IS NULL
        GROUP BY f.id
        """,
    )
    fun observeFoodStock(): Flow<List<FoodStockRow>>
}

@Dao
interface MovementDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: InventoryMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movements: List<InventoryMovementEntity>)

    @Query("SELECT * FROM movements WHERE lotId = :lotId ORDER BY occurredAt DESC")
    fun observeForLot(lotId: String): Flow<List<InventoryMovementEntity>>

    @Query("SELECT * FROM movements ORDER BY occurredAt")
    suspend fun all(): List<InventoryMovementEntity>

    @Query("SELECT * FROM movements WHERE lotId = :lotId ORDER BY occurredAt")
    suspend fun forLot(lotId: String): List<InventoryMovementEntity>

    /**
     * Every discard since a moment, with the food it belonged to. The movement is
     * the record and outlives the lot, so this reaches the food through the lot and
     * a movement whose lot is gone simply is not counted.
     */
    @Query(
        """
        SELECT f.id AS foodId, f.name AS foodName, m.occurredAt AS occurredAt
        FROM movements m
        JOIN lots l ON l.id = m.lotId
        JOIN foods f ON f.id = l.foodId
        WHERE m.kind = 'WASTE' AND m.occurredAt >= :since
        ORDER BY m.occurredAt DESC
        """,
    )
    fun observeWasteSince(since: Long): Flow<List<WasteRow>>

    @Query("SELECT * FROM movements WHERE syncedAt IS NULL ORDER BY occurredAt LIMIT :limit")
    suspend fun pendingSync(limit: Int = 200): List<InventoryMovementEntity>

    @Query("UPDATE movements SET syncedAt = :at WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>, at: Long)

    @Query("DELETE FROM movements")
    suspend fun deleteAll()
}

@Dao
interface LocationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(locations: List<StorageLocationEntity>)

    @Upsert
    suspend fun upsert(location: StorageLocationEntity)

    @Query("SELECT * FROM locations WHERE deletedAt IS NULL ORDER BY sortOrder")
    fun observeAll(): Flow<List<StorageLocationEntity>>

    @Query("SELECT * FROM locations ORDER BY sortOrder")
    suspend fun all(): List<StorageLocationEntity>

    @Query("UPDATE locations SET name = :name WHERE id = :id")
    suspend fun rename(id: String, name: String)

    @Query("UPDATE locations SET windowDays = :days, version = version + 1 WHERE id = :id")
    suspend fun setWindow(id: String, days: Int?)

    @Query("UPDATE locations SET deletedAt = :at, version = version + 1 WHERE id = :id")
    suspend fun softDelete(id: String, at: Long)

    @Query("SELECT * FROM locations WHERE id = :id")
    suspend fun byId(id: String): StorageLocationEntity?

    @Query("SELECT COUNT(*) FROM locations")
    suspend fun count(): Int

    @Query("DELETE FROM locations")
    suspend fun deleteAll()
}

@Dao
interface ShoppingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(list: ShoppingListEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLists(lists: List<ShoppingListEntity>)

    @Query("UPDATE shopping_lists SET name = :name, updatedAt = :at WHERE id = :id")
    suspend fun renameList(id: String, name: String, at: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: ShoppingListItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<ShoppingListItemEntity>)

    @Query("DELETE FROM shopping_lists")
    suspend fun deleteAllLists()

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAllItems()

    @Query("SELECT * FROM shopping_lists ORDER BY createdAt")
    fun observeLists(): Flow<List<ShoppingListEntity>>

    @Query("SELECT * FROM shopping_lists ORDER BY createdAt LIMIT 1")
    suspend fun defaultList(): ShoppingListEntity?

    @Query("SELECT * FROM shopping_lists ORDER BY createdAt")
    suspend fun allLists(): List<ShoppingListEntity>

    @Query("SELECT * FROM shopping_items WHERE listId = :listId AND deletedAt IS NULL ORDER BY isChecked, createdAt")
    fun observeItems(listId: String): Flow<List<ShoppingListItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE deletedAt IS NULL ORDER BY isChecked, createdAt")
    fun observeAllItems(): Flow<List<ShoppingListItemEntity>>

    @Query("SELECT * FROM shopping_items")
    suspend fun allItems(): List<ShoppingListItemEntity>

    @Query("SELECT * FROM shopping_items WHERE id = :id")
    suspend fun itemById(id: String): ShoppingListItemEntity?

    @Query("UPDATE shopping_items SET isChecked = :checked, updatedAt = :at WHERE id = :id")
    suspend fun setChecked(id: String, checked: Boolean, at: Long)

    @Query("UPDATE shopping_items SET deletedAt = :at, updatedAt = :at WHERE id = :id")
    suspend fun softDeleteItem(id: String, at: Long)

    @Query("UPDATE shopping_items SET deletedAt = NULL, updatedAt = :at WHERE id = :id")
    suspend fun restoreItem(id: String, at: Long)

    @Query("UPDATE shopping_items SET name = :name, quantity = :quantity, unit = :unit, updatedAt = :at WHERE id = :id")
    suspend fun updateItem(id: String, name: String, quantity: Double?, unit: String?, at: Long)

    @Query("SELECT id FROM shopping_items WHERE isChecked = 1 AND listId = :listId AND deletedAt IS NULL")
    suspend fun checkedIds(listId: String): List<String>
}
