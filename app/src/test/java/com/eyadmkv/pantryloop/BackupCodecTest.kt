package com.eyadmkv.pantryloop

import com.eyadmkv.pantryloop.data.BackupCodec
import com.eyadmkv.pantryloop.data.BackupSnapshot
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.FoodEntity
import com.eyadmkv.pantryloop.data.InventoryLotEntity
import com.eyadmkv.pantryloop.data.InventoryMovementEntity
import com.eyadmkv.pantryloop.data.ShoppingListEntity
import com.eyadmkv.pantryloop.data.ShoppingListItemEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The backup file is the only copy of this database that can leave the phone, so
 * what it carries is the whole point. These tests are on the codec alone: no
 * database, no UI.
 */
@RunWith(RobolectricTestRunner::class)
class BackupCodecTest {

    private val now = 1_766_000_000_000L

    private fun snapshot(): BackupSnapshot = BackupSnapshot(
        categories = listOf(
            CategoryEntity(id = "cat-dairy", key = "dairy", sortOrder = 1),
            CategoryEntity(id = "cat-gone", key = null, name = "Bulk", sortOrder = 2, deletedAt = now),
        ),
        foods = listOf(
            FoodEntity(
                id = "food-milk",
                name = "Milk",
                normalizedName = "milk",
                defaultUnit = "l",
                trackingMode = "QUANTITY",
                lowThreshold = 1.0,
                categoryId = "cat-dairy",
                createdAt = now,
                updatedAt = now,
            ),
            FoodEntity(
                id = "food-stew",
                name = "Lentil stew",
                normalizedName = "lentil stew",
                trackingMode = "QUANTITY",
                createdAt = now,
                updatedAt = now,
            ),
        ),
        lots = listOf(
            InventoryLotEntity(
                id = "lot-milk",
                foodId = "food-milk",
                locationId = "loc-fridge",
                quantity = 1.5,
                unit = "l",
                expiryDate = "2027-01-02",
                createdAt = now,
                updatedAt = now,
            ),
            InventoryLotEntity(
                id = "lot-stew",
                foodId = "food-stew",
                locationId = "loc-fridge",
                quantity = 2.0,
                unit = "pcs",
                expiryDate = "2026-12-28",
                source = "LEFTOVER",
                madeOn = "2026-12-25",
                shelfLifeDays = 3,
                notes = "with bread",
                createdAt = now,
                updatedAt = now,
            ),
        ),
        movements = listOf(
            InventoryMovementEntity(
                id = "mv-1",
                lotId = "lot-milk",
                kind = "TRANSFER",
                quantityDelta = 0.0,
                fromLocationId = "loc-pantry",
                fromLocationName = "Pantry",
                toLocationId = "loc-fridge",
                toLocationName = "Fridge",
                occurredAt = now,
                clientMutationId = "cm-1",
            ),
        ),
        locations = listOf(
            StorageLocationEntity(id = "loc-pantry", key = "pantry", sortOrder = 1),
            StorageLocationEntity(id = "loc-fridge", key = "fridge", sortOrder = 2, windowDays = 3),
            StorageLocationEntity(id = "loc-gone", key = null, name = "Garage", sortOrder = 3, deletedAt = now),
        ),
        lists = listOf(
            ShoppingListEntity(id = "list-shopping", name = "Shopping", createdAt = now, updatedAt = now),
            ShoppingListEntity(id = "list-gone", name = "Old", createdAt = now, updatedAt = now, deletedAt = now),
        ),
        items = listOf(
            ShoppingListItemEntity(
                id = "si-1",
                listId = "list-shopping",
                name = "Bread",
                quantity = 1.0,
                unit = "pack",
                createdAt = now,
                updatedAt = now,
            ),
        ),
    )

    @Test
    fun `a leftover keeps its made-on day and shelf life through a round trip`() {
        val decoded = BackupCodec.decode(BackupCodec.encode(snapshot()))
        val stew = decoded.lots.single { it.id == "lot-stew" }

        assertEquals("LEFTOVER", stew.source)
        assertEquals("2026-12-25", stew.madeOn)
        assertEquals(3, stew.shelfLifeDays)
        assertEquals("2026-12-28", stew.expiryDate)
        assertEquals("with bread", stew.notes)
    }

    @Test
    fun `archived categories places and lists stay archived`() {
        val decoded = BackupCodec.decode(BackupCodec.encode(snapshot()))

        assertNotNull(decoded.categories.single { it.id == "cat-gone" }.deletedAt)
        assertNotNull(decoded.locations.single { it.id == "loc-gone" }.deletedAt)
        assertNotNull(decoded.lists.single { it.id == "list-gone" }.deletedAt)
        assertNull(decoded.categories.single { it.id == "cat-dairy" }.deletedAt)
    }

    @Test
    fun `a place keeps its own reminder window through a round trip`() {
        val decoded = BackupCodec.decode(BackupCodec.encode(snapshot()))
        assertEquals(3, decoded.locations.single { it.id == "loc-fridge" }.windowDays)
        // The one that never had a window still has none, which is what inherit means.
        assertNull(decoded.locations.single { it.id == "loc-pantry" }.windowDays)
    }

    @Test
    fun `a schema 1 file gives every place no window so they all inherit`() {
        val json = javaClass.getResourceAsStream("/backup-schema-1.json")!!
            .bufferedReader().use { it.readText() }
        val ok = BackupCodec.inspect(json) as BackupCodec.Parsed.Ok
        assertTrue(ok.snapshot.locations.all { it.windowDays == null })
    }

    @Test
    fun `a movement keeps the place names it recorded`() {
        val decoded = BackupCodec.decode(BackupCodec.encode(snapshot()))
        val movement = decoded.movements.single()

        assertEquals("Pantry", movement.fromLocationName)
        assertEquals("Fridge", movement.toLocationName)
        assertEquals("cm-1", movement.clientMutationId)
    }

    @Test
    fun `every table survives a round trip`() {
        val decoded = BackupCodec.decode(BackupCodec.encode(snapshot()))

        assertEquals(2, decoded.categories.size)
        assertEquals(2, decoded.foods.size)
        assertEquals(2, decoded.lots.size)
        assertEquals(1, decoded.movements.size)
        assertEquals(3, decoded.locations.size)
        assertEquals(2, decoded.lists.size)
        assertEquals(1, decoded.items.size)
        assertEquals("milk", decoded.foods.single { it.id == "food-milk" }.normalizedName)
    }

    /**
     * The fixture is not hand-written: it is what the encoder produced before schema
     * 2, captured from the shipped code, because that is the file on the user's phone.
     */
    @Test
    fun `a schema 1 file still restores`() {
        val json = javaClass.getResourceAsStream("/backup-schema-1.json")!!
            .bufferedReader().use { it.readText() }

        val parsed = BackupCodec.inspect(json)
        assertTrue("expected a readable backup, got $parsed", parsed is BackupCodec.Parsed.Ok)
        val ok = parsed as BackupCodec.Parsed.Ok

        assertEquals(1, ok.preview.schemaVersion)
        assertEquals(3, ok.preview.counts.foods)
        assertEquals(3, ok.preview.counts.lots)
        assertEquals(2, ok.preview.counts.items)

        val snapshot = ok.snapshot
        // Schema 1 had no source, so every lot in it was a purchase; that is what the
        // row meant in that build and what restoring it must keep meaning.
        assertTrue(snapshot.lots.all { it.source == "PURCHASE" })
        assertNull(snapshot.lots.single { it.id == "lot-stew" }.madeOn)

        // What the file does carry survives untouched.
        val milk = snapshot.lots.single { it.id == "lot-milk" }
        assertEquals("2027-01-02", milk.expiryDate)
        assertEquals(1.5, milk.quantity!!, 0.0001)
        assertEquals("blue cap", milk.notes)
        assertEquals("l", milk.unit)
        assertEquals("LOW", snapshot.lots.single { it.id == "lot-eggs" }.stockState)
    }

    @Test
    fun `a file that is not a backup is reported not thrown`() {
        val photo = "\u0089PNG\r\n\u001a\n\u0000\u0000\u0000\rIHDR"
        val cases = listOf(
            photo,
            "",
            "[]",
            "{}",
            """{"app":"Other App","schemaVersion":1,"foods":[]}""",
            """{"app":"Pantry Loop","schemaVersion":1}""",
            """{"app":"Pantry Loop","schemaVersion":99,"foods":[]}""",
            """{"app":"Pantry Loop","schemaVersion":1,"foods":[{"name":"no id"}]}""",
        )

        cases.forEach { text ->
            val parsed = BackupCodec.inspect(text)
            assertTrue("expected Bad for: $text", parsed is BackupCodec.Parsed.Bad)
            assertTrue((parsed as BackupCodec.Parsed.Bad).reason.isNotBlank())
        }
    }

    @Test
    fun `a file from a newer build says so instead of being half read`() {
        val parsed = BackupCodec.inspect(
            """{"app":"Pantry Loop","schemaVersion":${BackupCodec.SCHEMA_VERSION + 1},"foods":[]}""",
        )
        val bad = parsed as BackupCodec.Parsed.Bad
        assertTrue(bad.reason.contains("newer"))
    }

    @Test
    fun `the preview counts what the restore will put in`() {
        val parsed = BackupCodec.inspect(BackupCodec.encode(snapshot())) as BackupCodec.Parsed.Ok

        assertEquals(2, parsed.preview.counts.foods)
        assertEquals(2, parsed.preview.counts.lots)
        assertEquals(2, parsed.preview.counts.categories)
        assertEquals(3, parsed.preview.counts.places)
        assertEquals(1, parsed.preview.counts.items)
        assertEquals(BackupCodec.SCHEMA_VERSION, parsed.preview.schemaVersion)
    }

    @Test
    fun `an empty database still produces a file that reads back`() {
        val empty = BackupSnapshot(
            categories = emptyList(),
            foods = emptyList(),
            lots = emptyList(),
            movements = emptyList(),
            locations = emptyList(),
            lists = emptyList(),
            items = emptyList(),
        )
        val parsed = BackupCodec.inspect(BackupCodec.encode(empty))

        assertTrue(parsed is BackupCodec.Parsed.Ok)
        assertEquals(0, (parsed as BackupCodec.Parsed.Ok).preview.counts.foods)
    }
}
