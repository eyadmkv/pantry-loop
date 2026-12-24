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
}
