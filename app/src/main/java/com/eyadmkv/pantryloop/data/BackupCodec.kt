package com.eyadmkv.pantryloop.data

import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * JSON export and restore, the format README calls core.
 *
 * The file is a complete dump of the local tables with a schema version. Restore
 * validates the structure before it touches anything and reports the counts so
 * the caller can show a preview before replacing data.
 */
object BackupCodec {

    const val SCHEMA_VERSION = 1

    data class Preview(
        val schemaVersion: Int,
        val categories: Int,
        val exportedAt: String?,
        val foods: Int,
        val lots: Int,
        val movements: Int,
        val shoppingItems: Int,
    )

    class InvalidBackup(message: String) : Exception(message)

    fun encode(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("app", "Pantry Loop")
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAt", Instant.now().toString())

        root.put("categories", JSONArray().apply {
            snapshot.categories.forEach { cat ->
                put(JSONObject().apply {
                    put("id", cat.id)
                    cat.key?.let { put("key", it) }
                    cat.name?.let { put("name", it) }
                    put("sortOrder", cat.sortOrder)
                })
            }
        })

        root.put("locations", JSONArray().apply {
            snapshot.locations.forEach { loc ->
                put(JSONObject().apply {
                    put("id", loc.id)
                    loc.key?.let { put("key", it) }
                    loc.name?.let { put("name", it) }
                    put("sortOrder", loc.sortOrder)
                })
            }
        })

        root.put("foods", JSONArray().apply {
            snapshot.foods.forEach { food ->
                put(JSONObject().apply {
                    put("id", food.id)
                    put("name", food.name)
                    put("normalizedName", food.normalizedName)
                    food.defaultUnit?.let { put("defaultUnit", it) }
                    food.categoryId?.let { put("categoryId", it) }
                    put("trackingMode", food.trackingMode)
                    food.lowThreshold?.let { put("lowThreshold", it) }
                    put("createdAt", food.createdAt)
                    put("updatedAt", food.updatedAt)
                    food.deletedAt?.let { put("deletedAt", it) }
                })
            }
        })

        root.put("lots", JSONArray().apply {
            snapshot.lots.forEach { lot ->
                put(JSONObject().apply {
                    put("id", lot.id)
                    put("foodId", lot.foodId)
                    lot.locationId?.let { put("locationId", it) }
                    lot.quantity?.let { put("quantity", it) }
                    lot.unit?.let { put("unit", it) }
                    lot.stockState?.let { put("stockState", it) }
                    lot.expiryDate?.let { put("expiryDate", it) }
                    lot.openedAt?.let { put("openedAt", it) }
                    lot.notes?.let { put("notes", it) }
                    put("createdAt", lot.createdAt)
                    put("updatedAt", lot.updatedAt)
                    lot.deletedAt?.let { put("deletedAt", it) }
                })
            }
        })

        root.put("movements", JSONArray().apply {
            snapshot.movements.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("lotId", m.lotId)
                    put("kind", m.kind)
                    put("quantityDelta", m.quantityDelta)
                    m.unit?.let { put("unit", it) }
                    m.fromState?.let { put("fromState", it) }
                    m.fromLocationId?.let { put("fromLocationId", it) }
                    m.toLocationId?.let { put("toLocationId", it) }
                    m.toState?.let { put("toState", it) }
                    m.note?.let { put("note", it) }
                    put("occurredAt", m.occurredAt)
                    m.reversesMovementId?.let { put("reversesMovementId", it) }
                })
            }
        })

        root.put("shoppingLists", JSONArray().apply {
            snapshot.lists.forEach { list ->
                put(JSONObject().apply {
                    put("id", list.id)
                    put("name", list.name)
                    put("createdAt", list.createdAt)
                    put("updatedAt", list.updatedAt)
                })
            }
        })

        root.put("shoppingItems", JSONArray().apply {
            snapshot.items.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("listId", item.listId)
                    put("name", item.name)
                    item.quantity?.let { put("quantity", it) }
                    item.unit?.let { put("unit", it) }
                    put("isChecked", item.isChecked)
                    item.foodId?.let { put("foodId", it) }
                    put("createdAt", item.createdAt)
                    put("updatedAt", item.updatedAt)
                    item.deletedAt?.let { put("deletedAt", it) }
                })
            }
        })

        return root.toString(2)
    }

    fun preview(json: String): Preview {
        val root = parseRoot(json)
        return Preview(
            schemaVersion = root.optInt("schemaVersion", -1),
            categories = root.optJSONArray("categories")?.length() ?: 0,
            exportedAt = root.optString("exportedAt", null),
            foods = root.optJSONArray("foods")?.length() ?: 0,
            lots = root.optJSONArray("lots")?.length() ?: 0,
            movements = root.optJSONArray("movements")?.length() ?: 0,
            shoppingItems = root.optJSONArray("shoppingItems")?.length() ?: 0,
        )
    }

    fun decode(json: String): BackupSnapshot {
        val root = parseRoot(json)
        val version = root.optInt("schemaVersion", -1)
        if (version > SCHEMA_VERSION) {
            throw InvalidBackup("Backup was written by a newer version of Pantry Loop (schema $version).")
        }

        val categories = root.optJSONArray("categories").objects().map { o ->
            CategoryEntity(
                id = o.require("id"),
                key = o.optString("key", null),
                name = o.optString("name", null),
                sortOrder = o.optInt("sortOrder", 0),
            )
        }

        val locations = root.optJSONArray("locations").objects().map { o ->
            StorageLocationEntity(
                id = o.require("id"),
                key = o.optString("key", null),
                name = o.optString("name", null),
                sortOrder = o.optInt("sortOrder", 0),
            )
        }

        val foods = root.optJSONArray("foods").objects().map { o ->
            val mode = o.optString("trackingMode", TrackingMode.QUANTITY.name)
            if (mode !in TrackingMode.entries.map { it.name }) {
                throw InvalidBackup("Unknown tracking mode: $mode")
            }
            FoodEntity(
                id = o.require("id"),
                name = o.require("name"),
                normalizedName = o.optString("normalizedName", o.require("name").trim().lowercase()),
                defaultUnit = o.optString("defaultUnit", null)?.takeIf { MeasureUnit.fromCode(it) != null },
                trackingMode = mode,
                lowThreshold = if (o.has("lowThreshold")) o.getDouble("lowThreshold") else null,
                categoryId = o.optString("categoryId", null),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
                deletedAt = if (o.has("deletedAt")) o.getLong("deletedAt") else null,
            )
        }

        val lots = root.optJSONArray("lots").objects().map { o ->
            InventoryLotEntity(
                id = o.require("id"),
                foodId = o.require("foodId"),
                locationId = o.optString("locationId", null),
                quantity = if (o.has("quantity")) o.getDouble("quantity") else null,
                unit = o.optString("unit", null)?.takeIf { MeasureUnit.fromCode(it) != null },
                stockState = o.optString("stockState", null)?.takeIf { s -> StockState.entries.any { it.name == s } },
                expiryDate = o.optString("expiryDate", null)?.takeIf { runCatching { java.time.LocalDate.parse(it) }.isSuccess },
                openedAt = if (o.has("openedAt")) o.getLong("openedAt") else null,
                notes = o.optString("notes", null),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
                deletedAt = if (o.has("deletedAt")) o.getLong("deletedAt") else null,
            )
        }

        val movements = root.optJSONArray("movements").objects().map { o ->
            val kind = o.optString("kind", MovementKind.ADJUSTMENT.name)
            InventoryMovementEntity(
                id = o.require("id"),
                lotId = o.require("lotId"),
                kind = if (MovementKind.entries.any { it.name == kind }) kind else MovementKind.ADJUSTMENT.name,
                quantityDelta = o.optDouble("quantityDelta", 0.0),
                unit = o.optString("unit", null),
                fromState = o.optString("fromState", null),
                fromLocationId = o.optString("fromLocationId", null),
                toLocationId = o.optString("toLocationId", null),
                toState = o.optString("toState", null),
                note = o.optString("note", null),
                // A backup written without a timestamp must not restore a movement
                // at epoch zero (1 Jan 1970); fall back to now.
                occurredAt = o.optLong("occurredAt", 0L).takeIf { it > 0L }
                    ?: System.currentTimeMillis(),
                reversesMovementId = o.optString("reversesMovementId", null),
            )
        }

        val lists = root.optJSONArray("shoppingLists").objects().map { o ->
            ShoppingListEntity(
                id = o.require("id"),
                name = o.require("name"),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
            )
        }

        val items = root.optJSONArray("shoppingItems").objects().map { o ->
            ShoppingListItemEntity(
                id = o.require("id"),
                listId = o.require("listId"),
                name = o.require("name"),
                quantity = if (o.has("quantity")) o.getDouble("quantity") else null,
                unit = o.optString("unit", null),
                isChecked = o.optBoolean("isChecked", false),
                foodId = o.optString("foodId", null),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
                deletedAt = if (o.has("deletedAt")) o.getLong("deletedAt") else null,
            )
        }

        return BackupSnapshot(categories, foods, lots, movements, locations, lists, items)
    }

    private fun parseRoot(json: String): JSONObject {
        val root = runCatching { JSONObject(json) }
            .getOrElse { throw InvalidBackup("That file is not valid JSON.") }
        if (!root.has("schemaVersion") || !root.has("foods")) {
            throw InvalidBackup("That file is not a Pantry Loop backup.")
        }
        return root
    }

    private fun JSONArray?.objects(): List<JSONObject> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }
    }

    private fun JSONObject.require(key: String): String {
        val value = optString(key, "")
        if (value.isBlank()) throw InvalidBackup("Backup is missing required field: $key")
        return value
    }
}
