package com.eyadmkv.pantryloop.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room tables for engineering/data-model.md.
 *
 * Every user-owned table is scoped to a workspace, and every synchronised row
 * carries a server-assigned version and a tombstone, which is what the sync
 * protocol needs (sync-protocol.md §4, §9). This build still ships a single
 * local workspace; the schema no longer assumes that is the only possibility.
 */

/** The workspace a fresh install creates for itself (DEC-007, DEC-013). */
const val LOCAL_WORKSPACE_ID = "ws-local"

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** personal or household (data-model.md §3.2). */
    val type: String,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Long = 0,
    val deletedAt: Long? = null,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    /** Stable key for seeded categories, so the label can be localized. */
    val key: String? = null,
    /** Name for user-defined categories. */
    val name: String? = null,
    val sortOrder: Int,
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
    /** Archived rather than deleted: a food filed here keeps its history. */
    val deletedAt: Long? = null,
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
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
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
    /** The day a leftover was cooked, ISO yyyy-MM-dd. NULL on a purchased lot (DEC-032). */
    val madeOn: String? = null,
    /** Days a leftover keeps after the day it was cooked. NULL means the default applies (DEC-033). */
    val shelfLifeDays: Int? = null,
    val openedAt: Long? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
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
    /**
     * The place names as they were when the movement was written. A movement has
     * to be a complete record of what happened, not a pointer into a table whose
     * rows can be renamed or archived later.
     */
    val fromLocationName: String? = null,
    val toLocationName: String? = null,
    val note: String? = null,
    val occurredAt: Long,
    val reversesMovementId: String? = null,
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
    /**
     * Idempotency key: the same movement delivered twice must not apply twice.
     * Every movement gets one at creation, so a retry after a dropped response
     * carries the same key rather than minting a second movement on the server.
     */
    val clientMutationId: String? = java.util.UUID.randomUUID().toString(),
    /**
     * When the server acknowledged this movement. Null means it is still in the
     * outbox. The outbox is this column, not a second table: a movement is the
     * unit a sync sends, so a copy of it would be one more thing to keep true.
     */
    val syncedAt: Long? = null,
)

@Entity(tableName = "locations")
data class StorageLocationEntity(
    @PrimaryKey val id: String,
    /** Stable key for the seeded locations, so the label can be localized. */
    val key: String? = null,
    /** Name for user-defined locations. */
    val name: String? = null,
    val sortOrder: Int,
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
    /** Archived rather than deleted: lots keep their history and their movements. */
    val deletedAt: Long? = null,
    /**
     * How many days before its expiry a thing kept here should be brought up
     * (DEC-042). Null means the place inherits the window in settings, which is
     * what every place did before this column existed, so an upgrade changes
     * nothing until someone sets a window here on purpose.
     */
    val windowDays: Int? = null,
)

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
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
    val workspaceId: String = LOCAL_WORKSPACE_ID,
    val version: Long = 0,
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
    /** The place's own reminder window, or null when it inherits the global one. */
    val locationWindowDays: Int?,
    val source: String?,
    val madeOn: String?,
    val shelfLifeDays: Int?,
    val createdAt: Long,
    val categoryId: String?,
    val categoryKey: String?,
    val categoryName: String?,
)

/** One discard, for the month's count on Home (DEC-043). */
data class WasteRow(
    val foodId: String,
    val foodName: String,
    val occurredAt: Long,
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
