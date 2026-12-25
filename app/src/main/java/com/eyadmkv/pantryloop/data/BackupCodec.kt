package com.eyadmkv.pantryloop.data

import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * JSON export and restore (DEC-038).
 *
 * The file is a complete dump of the local tables with a schema version, written
 * as indented JSON so a person can read it and a text editor can repair it. A
 * backup that only the app can read is not a backup: the point of it is to outlive
 * the app.
 *
 * Schema 3 adds a place's own reminder window (DEC-042). A schema 2 file still
 * restores: a place with no window in the file inherits the one in settings, which
 * is exactly what every place did in that build.
 *
 * Schema 2 adds what schema 1 dropped: the leftover's own fields (source, the day
 * it was cooked, its shelf life), the archive tombstone on categories, places and
 * shopping lists, the place names snapshotted on movements, and the movement's
 * idempotency key. A schema 1 file still restores: every field it does not carry
 * has a defined default, which is what the row meant in that build.
 *
 * Nothing here touches the database. [encode] writes a string, [inspect] reads one
 * without throwing, and the caller decides whether to replace anything.
 */
object BackupCodec {

    const val SCHEMA_VERSION = 3

    /** How many of each thing a file holds, or a database holds. */
    data class Counts(
        val foods: Int = 0,
        val lots: Int = 0,
        val categories: Int = 0,
        val places: Int = 0,
        val items: Int = 0,
        val movements: Int = 0,
        val lists: Int = 0,
    )

    data class Preview(
        val schemaVersion: Int,
        val exportedAt: String?,
        val counts: Counts,
    )

    /**
     * The result of reading a file. Reading a stranger's file is a normal thing to
     * do and must never take the app down, so [inspect] answers with this instead
     * of throwing: a picker that accepts any file will be handed a photo eventually.
     */
    sealed interface Parsed {
        data class Ok(val preview: Preview, val snapshot: BackupSnapshot) : Parsed

        /** Not a Pantry Loop backup, or one this build cannot read. [reason] is user-facing. */
        data class Bad(val reason: String) : Parsed
    }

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
                    cat.deletedAt?.let { put("deletedAt", it) }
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
                    loc.deletedAt?.let { put("deletedAt", it) }
                    loc.windowDays?.let { put("windowDays", it) }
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
                    put("source", lot.source)
                    lot.madeOn?.let { put("madeOn", it) }
                    lot.shelfLifeDays?.let { put("shelfLifeDays", it) }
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
                    m.fromLocationName?.let { put("fromLocationName", it) }
                    m.toLocationId?.let { put("toLocationId", it) }
                    m.toLocationName?.let { put("toLocationName", it) }
                    m.toState?.let { put("toState", it) }
                    m.note?.let { put("note", it) }
                    put("occurredAt", m.occurredAt)
                    m.reversesMovementId?.let { put("reversesMovementId", it) }
                    m.clientMutationId?.let { put("clientMutationId", it) }
                    m.syncedAt?.let { put("syncedAt", it) }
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
                    list.deletedAt?.let { put("deletedAt", it) }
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

    /**
     * Read a file without throwing and without touching the database. A file that
     * is not a backup, or one written by a newer build, comes back as [Parsed.Bad]
     * carrying the sentence to show.
     */
    fun inspect(json: String): Parsed = try {
        val snapshot = decode(json)
        val root = parseRoot(json)
        Parsed.Ok(
            preview = Preview(
                schemaVersion = root.optInt("schemaVersion", -1),
                exportedAt = root.optString("exportedAt", null),
                counts = countsOf(snapshot),
            ),
            snapshot = snapshot,
        )
    } catch (e: InvalidBackup) {
        Parsed.Bad(e.message ?: "That file is not a Pantry Loop backup.")
    } catch (e: Exception) {
        Parsed.Bad("That file is not a Pantry Loop backup.")
    }

    fun countsOf(snapshot: BackupSnapshot): Counts = Counts(
        foods = snapshot.foods.size,
        lots = snapshot.lots.size,
        categories = snapshot.categories.size,
        places = snapshot.locations.size,
        items = snapshot.items.size,
        movements = snapshot.movements.size,
        lists = snapshot.lists.size,
    )

    fun decode(json: String): BackupSnapshot {
        val root = parseRoot(json)
        val version = root.optInt("schemaVersion", -1)
        if (version > SCHEMA_VERSION) {
            throw InvalidBackup(
                "This backup was written by a newer version of Pantry Loop (schema $version).",
            )
        }

        val categories = root.optJSONArray("categories").objects().map { o ->
            CategoryEntity(
                id = o.require("id"),
                key = o.optString("key", null),
                name = o.optString("name", null),
                sortOrder = o.optInt("sortOrder", 0),
                deletedAt = o.optLongOrNull("deletedAt"),
            )
        }

        val locations = root.optJSONArray("locations").objects().map { o ->
            StorageLocationEntity(
                id = o.require("id"),
                key = o.optString("key", null),
                name = o.optString("name", null),
                sortOrder = o.optInt("sortOrder", 0),
                deletedAt = o.optLongOrNull("deletedAt"),
                // Absent in a schema 1 or 2 file, and absent means "inherit the
                // window in settings", which is what those builds did (DEC-042).
                windowDays = o.optIntOrNull("windowDays"),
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
                deletedAt = o.optLongOrNull("deletedAt"),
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
                // A schema 1 file has no source: every lot in that build was a purchase.
                source = o.optString("source", "PURCHASE")
                    .takeIf { s -> com.eyadmkv.pantryloop.domain.LotSource.entries.any { it.name == s } }
                    ?: "PURCHASE",
                madeOn = o.optString("madeOn", null)?.takeIf { runCatching { java.time.LocalDate.parse(it) }.isSuccess },
                shelfLifeDays = o.optLongOrNull("shelfLifeDays")?.toInt(),
                openedAt = o.optLongOrNull("openedAt"),
                notes = o.optString("notes", null),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
                deletedAt = o.optLongOrNull("deletedAt"),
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
                fromLocationName = o.optString("fromLocationName", null),
                toLocationId = o.optString("toLocationId", null),
                toLocationName = o.optString("toLocationName", null),
                toState = o.optString("toState", null),
                note = o.optString("note", null),
                // A backup written without a timestamp must not restore a movement
                // at epoch zero (1 Jan 1970); fall back to now.
                occurredAt = o.optLong("occurredAt", 0L).takeIf { it > 0L }
                    ?: System.currentTimeMillis(),
                reversesMovementId = o.optString("reversesMovementId", null),
                clientMutationId = o.optString("clientMutationId", null),
                syncedAt = o.optLongOrNull("syncedAt"),
            )
        }

        val lists = root.optJSONArray("shoppingLists").objects().map { o ->
            ShoppingListEntity(
                id = o.require("id"),
                name = o.require("name"),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L),
                deletedAt = o.optLongOrNull("deletedAt"),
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
                deletedAt = o.optLongOrNull("deletedAt"),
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
        val app = root.optString("app", "")
        if (app.isNotEmpty() && app != "Pantry Loop") {
            throw InvalidBackup("That file was written by $app, not Pantry Loop.")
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

    /** A JSON null, a missing key and 0 all mean "no value" for an optional epoch millis. */
    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) getLong(key).takeIf { it > 0L } else null

    /** Absent or null both mean "no value here", which for a window means inherit. */
    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) getInt(key).takeIf { it > 0 } else null
}
