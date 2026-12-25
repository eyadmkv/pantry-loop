package com.eyadmkv.pantryloop

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eyadmkv.pantryloop.data.AppDatabase
import com.eyadmkv.pantryloop.data.InventoryRepository
import com.eyadmkv.pantryloop.domain.LotSource
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The 6 to 7 upgrade, against a database that already holds rows.
 *
 * This is the part of the leftover feature that can lose someone's data, so it is
 * tested on a file database with real content rather than an empty one: the schema
 * is built, rows are written, the two new columns are taken away again and the
 * version is set back to 6, which is the state a phone that ran 0.3.0 is in. Then
 * Room is opened on top of it with the migration, exactly as the app opens it, and
 * every row has to come back with its id, quantity, stock state and expiry date
 * intact, reading as a purchase rather than turning into a leftover.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LeftoverMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "migration-test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    private fun openWithRoom(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, name)
        .addMigrations(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
        )
        .allowMainThreadQueries()
        .build()

    @Test
    fun aDatabaseFromThePreviousVersionKeepsItsRowsAndTheyReadAsPurchases() = runTest {
        // 1. A populated database at the current schema.
        val before = openWithRoom()
        val repo = InventoryRepository(before)
        val milk = repo.addItem(
            name = "Milk",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.5,
            unit = MeasureUnit.LITER,
            stockState = null,
            expiryDate = LocalDate.of(2027, 1, 4),
            locationId = null,
            notes = "fridge door",
        )
        val spinach = repo.addItem(
            name = "Spinach",
            trackingMode = TrackingMode.STOCK_STATE,
            quantity = null,
            unit = null,
            stockState = StockState.LOW,
            expiryDate = LocalDate.of(2026, 12, 26),
            locationId = null,
            notes = null,
        )
        val soup = repo.addItem(
            name = "Soup",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 2.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = LocalDate.of(2026, 12, 27),
            locationId = null,
            notes = null,
            source = LotSource.LEFTOVER,
            madeOn = LocalDate.of(2026, 12, 24),
            shelfLifeDays = 3,
        )
        before.close()

        // 2. Back to what 0.3.0 shipped: the same table without the two new columns,
        // and version 6. Robolectric's SQLite predates ALTER TABLE DROP COLUMN, so the
        // table is rebuilt from its own DDL with those two columns removed, which is
        // the same shape 0.3.0 created and what the migration has to cope with.
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { raw ->
            val ddl = raw.rawQuery("SELECT sql FROM sqlite_master WHERE type='table' AND name='lots'", null)
                .use { c -> c.moveToFirst(); c.getString(0) }
            val indexes = mutableListOf<String>()
            raw.rawQuery("SELECT sql FROM sqlite_master WHERE type='index' AND tbl_name='lots' AND sql IS NOT NULL", null)
                .use { c -> while (c.moveToNext()) indexes.add(c.getString(0)) }

            val withoutNewColumns = ddl
                .replace("`madeOn` TEXT, ", "")
                .replace("`shelfLifeDays` INTEGER, ", "")
                .replace("CREATE TABLE IF NOT EXISTS `lots`", "CREATE TABLE `lots_v6`")
                .replace("CREATE TABLE `lots`", "CREATE TABLE `lots_v6`")
            assertTrue("the old shape still has the new column in it", !withoutNewColumns.contains("madeOn"))

            raw.execSQL("PRAGMA foreign_keys=off")
            raw.execSQL(withoutNewColumns)
            raw.execSQL(
                "INSERT INTO `lots_v6` " +
                    "(id, foodId, locationId, quantity, unit, stockState, expiryDate, source, openedAt, " +
                    "notes, createdAt, updatedAt, deletedAt, workspaceId, version) " +
                    "SELECT id, foodId, locationId, quantity, unit, stockState, expiryDate, source, openedAt, " +
                    "notes, createdAt, updatedAt, deletedAt, workspaceId, version FROM `lots`",
            )
            raw.execSQL("DROP TABLE `lots`")
            raw.execSQL("ALTER TABLE `lots_v6` RENAME TO `lots`")
            indexes.forEach { raw.execSQL(it) }

            // The places table too: version 6 predates DEC-042, so it had no window
            // column, and a 7 to 8 migration that adds one has to find it missing.
            raw.execSQL(
                "CREATE TABLE `locations_v6` (`id` TEXT NOT NULL, `key` TEXT, `name` TEXT, " +
                    "`sortOrder` INTEGER NOT NULL, `workspaceId` TEXT NOT NULL, " +
                    "`version` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))",
            )
            raw.execSQL(
                "INSERT INTO `locations_v6` (id, key, name, sortOrder, workspaceId, version, deletedAt) " +
                    "SELECT id, key, name, sortOrder, workspaceId, version, deletedAt FROM `locations`",
            )
            // A place that existed in that build, so the upgrade has one to leave alone.
            raw.execSQL(
                "INSERT OR IGNORE INTO `locations_v6` (id, key, name, sortOrder, workspaceId, version, deletedAt) " +
                    "VALUES ('loc-fridge', 'fridge', NULL, 1, 'local', 0, NULL)",
            )
            raw.execSQL("DROP TABLE `locations`")
            raw.execSQL("ALTER TABLE `locations_v6` RENAME TO `locations`")
            raw.execSQL("PRAGMA user_version = 6")
        }

        // 3. Open the app's database on top of it.
        val after = openWithRoom()
        val rows = after.lotDao().let { InventoryRepository(after).observeInventory().first() }

        assertEquals(3, rows.size)
        val milkRow = rows.first { it.name == "Milk" }
        assertEquals(milk, milkRow.lotId)
        assertEquals(1.5, milkRow.quantity!!, 0.0001)
        assertEquals(MeasureUnit.LITER, milkRow.unit)
        assertEquals(LocalDate.of(2027, 1, 4), milkRow.expiryDate)
        assertEquals(LotSource.PURCHASE, milkRow.source)
        assertNull(milkRow.madeOn)

        // DEC-042: a place that existed before the window column has none, which is
        // how it inherits the window in settings. The upgrade changes nothing.
        val fridge = after.locationDao().all().single { it.id == "loc-fridge" }
        assertNull(fridge.windowDays)

        val spinachRow = rows.first { it.name == "Spinach" }
        assertEquals(spinach, spinachRow.lotId)
        assertEquals(StockState.LOW, spinachRow.stockState)
        assertEquals(LocalDate.of(2026, 12, 26), spinachRow.expiryDate)

        // The leftover keeps being a leftover, and keeps its expiry date even though
        // the two columns that produced it are gone: the date is the lot's own.
        val soupRow = rows.first { it.name == "Soup" }
        assertEquals(soup, soupRow.lotId)
        assertEquals(LotSource.LEFTOVER, soupRow.source)
        assertEquals(LocalDate.of(2026, 12, 27), soupRow.expiryDate)
        assertNull(soupRow.madeOn)
        assertNull(soupRow.shelfLifeDays)

        // And the new columns are usable straight after the upgrade.
        val newId = InventoryRepository(after).addItem(
            name = "Stew",
            trackingMode = TrackingMode.QUANTITY,
            quantity = 1.0,
            unit = MeasureUnit.PIECE,
            stockState = null,
            expiryDate = LocalDate.of(2026, 12, 27),
            locationId = null,
            notes = null,
            source = LotSource.LEFTOVER,
            madeOn = LocalDate.of(2026, 12, 24),
            shelfLifeDays = 3,
        )
        val stew = InventoryRepository(after).observeInventory().first().first { it.lotId == newId }
        assertEquals(LocalDate.of(2026, 12, 24), stew.madeOn)
        assertEquals(3, stew.shelfLifeDays)
        after.close()
    }
}
