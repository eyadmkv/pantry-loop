package com.eyadmkv.pantryloop

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import com.eyadmkv.pantryloop.data.AppDatabase
import com.eyadmkv.pantryloop.data.DATABASE_VERSION
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.FoodEntity
import com.eyadmkv.pantryloop.data.InventoryLotEntity
import com.eyadmkv.pantryloop.data.InventoryMovementEntity
import com.eyadmkv.pantryloop.data.ShoppingListEntity
import com.eyadmkv.pantryloop.data.ShoppingListItemEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.data.WorkspaceEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A schema change that ships without its migration must fail, loudly, and leave the
 * data where it is (DEC-049). The alternative - Room's destructive fallback - opens
 * the app on an empty database and says nothing, which for this app means a pantry
 * that silently disappears.
 *
 * The files here are real ones: created by the app's own database at its current
 * version, with a row in them, so what is being tested is the file a phone would
 * have rather than a hand-built approximation of one.
 */
@RunWith(RobolectricTestRunner::class)
class DatabaseVersionTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val name = "version-test.db"

    @After
    fun cleanUp() {
        context.deleteDatabase(name)
    }

    /** The app's database at its current version, with one category in it. */
    private fun createRealDatabase() {
        context.deleteDatabase(name)
        val db = AppDatabase.build(context, name)
        runBlocking {
            db.categoryDao().upsertAll(
                listOf(CategoryEntity(id = "cat-keep", key = "keep", sortOrder = 1)),
            )
        }
        db.close()
    }

    /** Rewrites the file's version, which is what a newer build would leave behind. */
    private fun setFileVersion(version: Int) {
        val path = context.getDatabasePath(name)
        SQLiteDatabase.openOrCreateDatabase(path, null).use { it.version = version }
    }

    private fun rawCategoryIds(): List<String> {
        val path = context.getDatabasePath(name)
        return SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            db.rawQuery("SELECT id FROM categories", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
        }
    }

    @Test
    fun `a database from a newer build fails instead of being replaced`() {
        createRealDatabase()
        setFileVersion(DATABASE_VERSION + 1)

        val failure = runCatching {
            val db = AppDatabase.build(context, name)
            runBlocking { db.categoryDao().all() }
        }

        assertTrue("opening a newer database should fail", failure.isFailure)
        assertTrue(
            "it should be Room refusing the version, not something else: ${failure.exceptionOrNull()}",
            failure.exceptionOrNull() is IllegalStateException,
        )
        assertEquals(
            "the file must be left alone rather than wiped",
            listOf("cat-keep"),
            rawCategoryIds(),
        )
    }

    @Test
    fun `a migration that is missing stops the open, and the data stays`() {
        createRealDatabase()

        // One version ahead of the app, with no migration registered for the step.
        val failure = runCatching {
            Room.databaseBuilder(context, FutureDatabase::class.java, name).build()
                .openHelper.writableDatabase
        }

        assertTrue("a missing migration must not be papered over", failure.isFailure)
        assertTrue(
            "the failure should name the missing migration: ${failure.exceptionOrNull()}",
            failure.exceptionOrNull()?.message?.contains("migration", ignoreCase = true) == true,
        )
        assertEquals("the row must still be on disk", listOf("cat-keep"), rawCategoryIds())
    }

    @Test
    fun `the destructive fallback is what turns a missing migration into a wipe`() {
        // The control case, kept so the reason for removing the fallback is not only
        // a sentence in a comment: the same file, the same missing migration, and the
        // only difference is one builder call.
        createRealDatabase()

        val opened = runCatching {
            Room.databaseBuilder(context, FutureDatabase::class.java, name)
                .fallbackToDestructiveMigration()
                .build()
                .openHelper.writableDatabase
        }

        assertTrue("with the fallback the open succeeds: ${opened.exceptionOrNull()}", opened.isSuccess)
        assertNull("and the row it could not migrate is gone, which is the wipe", rawCategoryIds().firstOrNull())
    }
}

/**
 * The real entities at a version this build does not ship, used only to put a missing
 * migration in front of Room without inventing a schema.
 */
@Database(
    entities = [
        CategoryEntity::class,
        FoodEntity::class,
        InventoryLotEntity::class,
        InventoryMovementEntity::class,
        StorageLocationEntity::class,
        ShoppingListEntity::class,
        ShoppingListItemEntity::class,
        WorkspaceEntity::class,
    ],
    version = 9,
    exportSchema = false,
)
abstract class FutureDatabase : RoomDatabase()
