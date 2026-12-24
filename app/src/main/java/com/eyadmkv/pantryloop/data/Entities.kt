package com.eyadmkv.pantryloop.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room tables for the local-only slice of engineering/data-model.md.
 *
 * Names and columns follow the document where this slice touches them. Sync
 * metadata (version, workspace, outbox) is deliberately absent: there is no
 * server in this build, and inventing one would misrepresent the product.
 */

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    /** Stable key for seeded categories, so the label can be localized. */
    val key: String? = null,
    /** Name for user-defined categories. */
    val name: String? = null,
    val sortOrder: Int,
)

@Entity(
    tableName = "foods",
    indices = [Index("normalizedName"), Index("categoryId")],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class FoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val normalizedName: String,
    val defaultUnit: String? = null,
    val trackingMode: String,
    val lowThreshold: Double? = null,
    val categoryId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    /** Tombstone. Deleted food definitions disappear from the app but keep their history. */
    val deletedAt: Long? = null,
)

@Entity(
    tableName = "lots",
    foreignKeys = [
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["id"],
            childColumns = ["foodId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = StorageLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("foodId"), Index("locationId"), Index("expiryDate")],
)
data class InventoryLotEntity(
    @PrimaryKey val id: String,
    val foodId: String,
    val locationId: String? = null,
    val quantity: Double? = null,
    val unit: String? = null,
    val stockState: String? = null,
    /** ISO calendar date, yyyy-MM-dd. NULL means the user did not enter a date. */
    val expiryDate: String? = null,
    /** Where the lot came from: PURCHASE or LEFTOVER (DEC-022). */
    val source: String = "PURCHASE",
    val openedAt: Long? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

@Entity(
    tableName = "movements",
    foreignKeys = [
        ForeignKey(
            entity = InventoryLotEntity::class,
            parentColumns = ["id"],
            childColumns = ["lotId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("lotId"), Index("occurredAt")],
)
data class InventoryMovementEntity(
    @PrimaryKey val id: String,
    val lotId: String,
    val kind: String,
    val quantityDelta: Double,
    val unit: String? = null,
    /** Stock-state movements record the transition instead of a number (DEC-025). */
    val fromState: String? = null,
    val toState: String? = null,
    /** Transfer movements record where the lot came from and went to. */
    val fromLocationId: String? = null,
    val toLocationId: String? = null,
    val note: String? = null,
    val occurredAt: Long,
    val reversesMovementId: String? = null,
)

@Entity(tableName = "locations")
data class StorageLocationEntity(
    @PrimaryKey val id: String,
    /** Stable key for the seeded locations, so the label can be localized. */
    val key: String? = null,
    /** Name for user-defined locations. */
    val name: String? = null,
    val sortOrder: Int,
)

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("listId")],
)
data class ShoppingListItemEntity(
    @PrimaryKey val id: String,
    val listId: String,
    val name: String,
    val quantity: Double? = null,
    val unit: String? = null,
    val isChecked: Boolean = false,
    val foodId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

/** Projection: a lot with its food, category and location, for the inventory list. */
data class LotWithFood(
    val lotId: String,
    val foodId: String,
    val name: String,
    val trackingMode: String,
    val quantity: Double?,
    val unit: String?,
    val stockState: String?,
    val lowThreshold: Double?,
    val expiryDate: String?,
    val notes: String?,
    val openedAt: Long?,
    val locationId: String?,
    val locationKey: String?,
    val locationName: String?,
    val source: String?,
    val categoryId: String?,
    val categoryKey: String?,
    val categoryName: String?,
)

/** Projection: stock rolled up per food, for the shopping generator. */
data class FoodStockRow(
    val foodId: String,
    val name: String,
    val trackingMode: String,
    val defaultUnit: String?,
    val lowThreshold: Double?,
    val activeLotCount: Int,
    val totalQuantity: Double?,
    val anyOut: Int,
    val anyLow: Int,
    val soonestExpiry: String?,
)
