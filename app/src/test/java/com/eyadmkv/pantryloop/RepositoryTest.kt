package com.eyadmkv.pantryloop

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eyadmkv.pantryloop.data.AppDatabase
import com.eyadmkv.pantryloop.data.InventoryRepository
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Repository behaviour against a real in-memory Room database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: InventoryRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        repo = InventoryRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `seeding creates categories, locations and one list`() = runTest {
        repo.ensureSeeded()
        assertEquals(6, repo.snapshot().categories.size)
        assertEquals(3, repo.snapshot().locations.size)
        assertEquals(1, repo.snapshot().lists.size)
    }

    @Test
    fun `a leftover keeps its source and its place`() = runTest {
        repo.ensureSeeded()
        val fridge = repo.snapshot().locations.first { it.key == "fridge" }.id
        repo.addItem(
            name = "Leftover pasta",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = LocalDate.of(2026, 12, 24),
            locationId = fridge,
            source = com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER,
        )
        val lot = repo.snapshot().lots.single()
        assertEquals("LEFTOVER", lot.source)
        assertEquals(fridge, lot.locationId)
        val purchased = repo.addItem(
            name = "Milk",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = null,
            locationId = fridge,
        )
        val milk = repo.snapshot().lots.first { it.id == purchased }
        assertEquals("PURCHASE", milk.source)
    }

    @Test
    fun `a movement records now, not epoch zero`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Milk",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = null,
            locationId = repo.snapshot().locations.first { it.key == "fridge" }.id,
        )
        repo.consume(lotId, 1.0)
        val movements = repo.snapshot().movements.filter { it.lotId == lotId }
        assertTrue(movements.isNotEmpty())
        val now = System.currentTimeMillis()
        movements.forEach { movement ->
            assertTrue(
                "movement ${movement.kind} has timestamp ${movement.occurredAt}",
                movement.occurredAt > now - 60_000L,
            )
            val date = java.time.Instant.ofEpochMilli(movement.occurredAt)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
            assertEquals(java.time.LocalDate.now(), date)
        }
    }

    @Test
    fun `category is stored with the food and survives an edit`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Milk",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = null,
            locationId = "loc-fridge",
            categoryId = "cat-dairy",
        )
        val entry = repo.observeInventory().first().first { it.lotId == lotId }
        assertEquals("cat-dairy", entry.categoryId)
        assertEquals("dairy", entry.categoryKey)

        repo.editItem(
            lotId = lotId,
            name = "Milk",
            quantity = 2.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = null,
            locationId = "loc-fridge",
            notes = null,
            categoryId = "cat-protein",
        )
        val edited = repo.observeInventory().first().first { it.lotId == lotId }
        assertEquals("cat-protein", edited.categoryId)
    }

    @Test
    fun `transfer changes the location and records a movement`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Rice",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.KILOGRAM,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        repo.transfer(lotId, "loc-freezer")

        val entry = repo.observeInventory().first().first { it.lotId == lotId }
        assertEquals("freezer", entry.locationKey)

        val movements = repo.observeMovements(lotId).first()
        val transfer = movements.first { it.kind == MovementKind.TRANSFER }
        assertEquals("loc-pantry", transfer.fromLocationId)
        assertEquals("loc-freezer", transfer.toLocationId)
    }

    @Test
    fun `a transfer to the same place records nothing`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Beans",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.KILOGRAM,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        repo.transfer(lotId, "loc-pantry")
        assertTrue(repo.observeMovements(lotId).first().none { it.kind == MovementKind.TRANSFER })
    }

    @Test
    fun `used up keeps the lot and zeroes it, delete hides it`() = runTest {
        repo.ensureSeeded()
        val usedUpId = repo.addItem(
            name = "Yoghurt",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = LocalDate.now().plusDays(2),
            locationId = "loc-fridge",
        )
        repo.markUsedUp(usedUpId)
        val usedUp = repo.observeInventory().first().first { it.lotId == usedUpId }
        assertEquals(0.0, usedUp.quantity!!, 0.001)
        assertTrue(usedUp.isOut)

        val deletedId = repo.addItem(
            name = "Tea",
            trackingMode = TrackingMode.STOCK_STATE,
            quantity = null,
            unit = null,
            stockState = StockState.PLENTY,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        repo.deleteLot(deletedId)
        assertNull(repo.observeInventory().first().firstOrNull { it.lotId == deletedId })
        // The history survives the tombstone.
        assertTrue(repo.observeMovements(deletedId).first().isNotEmpty())
    }

    @Test
    fun `backup round trip keeps categories and movements`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Olive oil",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = LocalDate.now().plusDays(40),
            locationId = "loc-pantry",
            categoryId = "cat-other",
        )
        repo.transfer(lotId, "loc-fridge")

        val json = com.eyadmkv.pantryloop.data.BackupCodec.encode(repo.snapshot())
        val snapshot = com.eyadmkv.pantryloop.data.BackupCodec.decode(json)
        assertEquals(6, snapshot.categories.size)
        assertEquals("cat-other", snapshot.foods.first { it.name == "Olive oil" }.categoryId)
        assertTrue(snapshot.movements.any { it.kind == MovementKind.TRANSFER.name })
        assertNotEquals(0, snapshot.lots.size)
    }

    @Test
    fun `undoing a delete restores the lot and records a compensating movement`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Rice",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.5,
            unit = MeasureUnit.KILOGRAM,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        val deleteMovement = repo.deleteLot(lotId)
        assertNull(repo.observeInventory().first().firstOrNull { it.lotId == lotId })

        repo.restoreLot(lotId, deleteMovement)

        val back = repo.observeInventory().first().first { it.lotId == lotId }
        assertEquals(1.5, back.quantity!!, 0.001)
        val history = repo.observeMovements(lotId).first()
        val removal = history.first { it.note == "deleted" }
        assertEquals(-1.5, removal.quantityDelta, 0.001)
        val undo = history.first { it.note == "undo delete" }
        assertEquals(1.5, undo.quantityDelta, 0.001)
        assertEquals(removal.id, undo.reversesMovementId)
    }

    @Test
    fun `undoing a food delete restores the food and every lot, each reversal linked`() = runTest {
        repo.ensureSeeded()
        val first = repo.addItem(
            name = "Yoghurt",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = null,
            locationId = "loc-fridge",
        )
        val second = repo.addItem(
            name = "Yoghurt",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = null,
            locationId = "loc-fridge",
        )
        val foodId = repo.observeInventory().first().first { it.lotId == first }.foodId
        assertEquals(foodId, repo.observeInventory().first().first { it.lotId == second }.foodId)

        val removals = repo.deleteFood(foodId)
        assertEquals(2, removals.size)
        assertTrue(repo.observeInventory().first().none { it.foodId == foodId })

        repo.restoreFood(foodId, removals)

        val back = repo.observeInventory().first().filter { it.foodId == foodId }
        assertEquals(2, back.size)
        assertEquals(2.0, back.first { it.lotId == first }.quantity!!, 0.001)
        removals.forEach { (lotId, removalId) ->
            val history = repo.observeMovements(lotId).first()
            assertEquals(-history.first { it.note == "undo delete" }.quantityDelta,
                history.first { it.note == "deleted" }.quantityDelta, 0.001)
            assertEquals(removalId, history.first { it.note == "undo delete" }.reversesMovementId)
        }
    }

    @Test
    fun `undoing a shopping item removal puts it back on the list`() = runTest {
        repo.ensureSeeded()
        val listId = repo.snapshot().lists.first().id
        repo.addToShopping(listId, "Bread", 1.0, MeasureUnit.PACK)
        val item = repo.observeShopping(listId).first().first { it.name == "Bread" }

        assertTrue(repo.removeShoppingItem(item.id))
        assertTrue(repo.observeShopping(listId).first().none { it.id == item.id })

        repo.restoreShoppingItem(item.id)
        assertTrue(repo.observeShopping(listId).first().any { it.id == item.id })
    }

    @Test
    fun `adjusting to a count records the difference in both directions`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Tuna",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 4.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        assertTrue(repo.adjustTo(lotId, 3.0))
        assertEquals(3.0, repo.observeInventory().first().first { it.lotId == lotId }.quantity!!, 0.001)

        // A count that finds more than the app thought is recorded as an increase.
        assertTrue(repo.adjustTo(lotId, 5.0))
        assertEquals(5.0, repo.observeInventory().first().first { it.lotId == lotId }.quantity!!, 0.001)

        val history = repo.observeMovements(lotId).first().filter { it.note == "counted" }
        assertEquals(2, history.size)
        // Newest first: the increase from the second count, then the decrease.
        assertEquals(listOf(2.0, -1.0), history.map { it.quantityDelta })

        // A negative count is refused and changes nothing.
        assertTrue(!repo.adjustTo(lotId, -1.0))
        assertEquals(5.0, repo.observeInventory().first().first { it.lotId == lotId }.quantity!!, 0.001)
    }

    @Test
    fun `waste takes stock away as its own kind and refuses to go below zero`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Bread",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        assertTrue(repo.recordWaste(lotId, 0.25))
        assertEquals(0.75, repo.observeInventory().first().first { it.lotId == lotId }.quantity!!, 0.001)

        // More than is there is refused, and nothing moves.
        assertTrue(!repo.recordWaste(lotId, 2.0))
        assertEquals(0.75, repo.observeInventory().first().first { it.lotId == lotId }.quantity!!, 0.001)

        // Zero and negatives are refused too: waste is a real amount of real food.
        assertTrue(!repo.recordWaste(lotId, 0.0))
        assertTrue(!repo.recordWaste(lotId, -1.0))

        val waste = repo.observeMovements(lotId).first().filter { it.kind == MovementKind.WASTE }
        assertEquals(1, waste.size)
        assertEquals(-0.25, waste.single().quantityDelta, 0.001)
        assertTrue(repo.observeMovements(lotId).first().none { it.kind == MovementKind.CONSUME })
    }

    @Test
    fun `a second batch is another lot of the same food, not a duplicate food`() = runTest {
        repo.ensureSeeded()
        val first = repo.addItem(
            name = "Milk",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = LocalDate.now().plusDays(3),
            locationId = "loc-fridge",
        )
        val second = repo.addItem(
            name = "milk",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = LocalDate.now().plusDays(9),
            locationId = "loc-fridge",
        )
        val entries = repo.observeInventory().first()
        // Two lots, two dates, and exactly one food behind them.
        assertEquals(2, entries.count { it.name.equals("Milk", ignoreCase = true) })
        assertEquals(
            entries.first { it.lotId == first }.foodId,
            entries.first { it.lotId == second }.foodId,
        )
        assertEquals(1, repo.snapshot().foods.count { it.name.equals("Milk", ignoreCase = true) })
    }

    @Test
    fun `every movement carries its own idempotency key`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Coffee",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.PACK,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        repo.consume(lotId, 1.0)
        repo.recordWaste(lotId, 0.5)

        val history = repo.observeMovements(lotId).first()
        assertTrue(history.isNotEmpty())

        // The key is stored with the row, so reading it twice cannot mint a new one.
        val stored = db.movementDao().observeForLot(lotId).first()
        assertEquals(stored.size, stored.mapNotNull { it.clientMutationId }.size)
        assertEquals(stored.size, stored.mapNotNull { it.clientMutationId }.toSet().size)
    }

    @Test
    fun `the outbox is every unacknowledged movement, and acknowledging keeps the history`() = runTest {
        repo.ensureSeeded()
        val lotId = repo.addItem(
            name = "Flour",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 3.0,
            unit = MeasureUnit.KILOGRAM,
            stockState = null,
            expiryDate = null,
            locationId = "loc-pantry",
        )
        repo.consume(lotId, 1.0)
        repo.recordWaste(lotId, 0.5)

        val pending = repo.pendingSync()
        assertTrue(pending.isNotEmpty())
        assertEquals(pending.size, pending.mapNotNull { it.clientMutationId }.toSet().size)

        repo.markSynced(pending.map { it.id })
        assertTrue(repo.pendingSync().isEmpty())

        // The rows themselves stay: delivery is a watermark, not a delete.
        assertEquals(pending.size, repo.observeMovements(lotId).first().size)
    }

    @Test
    fun `a shopping entry can be edited and a blank name is refused`() = runTest {
        repo.ensureSeeded()
        val listId = repo.snapshot().lists.first().id
        repo.addToShopping(listId, "Bread", 1.0, MeasureUnit.PACK)
        val item = repo.observeShopping(listId).first().first { it.name == "Bread" }

        assertTrue(repo.editShoppingItem(item.id, "Sourdough", 2.0, MeasureUnit.PACK))
        val edited = repo.observeShopping(listId).first().first { it.id == item.id }
        assertEquals("Sourdough", edited.name)
        assertEquals(2.0, edited.quantity!!, 0.001)

        // A blank name would leave a row nobody can act on, so it is refused.
        assertTrue(!repo.editShoppingItem(item.id, "   ", 2.0, MeasureUnit.PACK))
        assertEquals("Sourdough", repo.observeShopping(listId).first().first { it.id == item.id }.name)
    }

    @Test
    fun `places and categories can be made, renamed and archived without losing anything`() = runTest {
        repo.ensureSeeded()
        val garage = repo.createLocation("Garage shelf")!!
        // A name that folds to an existing one is refused, so there cannot be two.
        assertNull(repo.createLocation("garage  SHELF"))
        assertNull(repo.createLocation("   "))

        val lotId = repo.addItem(
            name = "Bleach",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = null,
            locationId = garage,
        )
        assertTrue(repo.renameLocation(garage, "Utility shelf"))

        // A second thing that stays in the garage, so archiving it has a resident.
        val sponges = repo.addItem(
            name = "Sponges",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = null,
            locationId = garage,
        )

        // The movement records the name as it was, not a pointer into a table.
        repo.transfer(lotId, "loc-fridge")
        val move = repo.observeMovements(lotId).first().first { it.kind == MovementKind.TRANSFER }
        assertEquals("Utility shelf", move.fromLocationName)
        assertTrue(move.toLocationName != null)

        // Archiving the place moves the lot to no place and keeps its history.
        assertTrue(repo.archiveLocation(garage))
        assertNull(repo.observeInventory().first().first { it.lotId == sponges }.locationKey)
        // The one that moved out before the archive keeps where it went.
        assertEquals("fridge", repo.observeInventory().first().first { it.lotId == lotId }.locationKey)
        assertTrue(repo.observeMovements(lotId).first().isNotEmpty())
        assertTrue(repo.snapshot().locations.none { it.id == garage && it.deletedAt == null })

        val cat = repo.createCategory("Cleaning")!!
        repo.setCategory(repo.observeInventory().first().first { it.lotId == lotId }.foodId, cat)
        assertTrue(repo.archiveCategory(cat))
        assertNull(repo.observeInventory().first().first { it.lotId == lotId }.categoryId)
        assertTrue(!repo.renameLocation("loc-fridge", "Cold room")) // seeded places keep their label
    }

    @Test
    fun `an archived place can be brought back, and what was unfiled stays unfiled`() = runTest {
        repo.ensureSeeded()
        val shelf = repo.createLocation("Shelf")!!
        val lotId = repo.addItem(
            name = "Jam",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = null,
            locationId = shelf,
        )
        assertTrue(repo.archiveLocation(shelf))
        assertNull(repo.observeInventory().first().first { it.lotId == lotId }.locationKey)
        assertTrue(repo.observeLocations().first().none { it.id == shelf })

        assertTrue(repo.restoreLocation(shelf))
        assertTrue(repo.observeLocations().first().any { it.id == shelf })
        // The lot is not quietly returned to the shelf: the app does not guess that.
        assertNull(repo.observeInventory().first().first { it.lotId == lotId }.locationKey)
    }
}
