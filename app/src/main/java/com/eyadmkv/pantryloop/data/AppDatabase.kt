package com.eyadmkv.pantryloop.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** The schema version this build ships. One place, so a test cannot drift from it. */
const val DATABASE_VERSION = 8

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
    version = DATABASE_VERSION,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun categoryDao(): CategoryDao
    abstract fun foodDao(): FoodDao
    abstract fun lotDao(): LotDao
    abstract fun movementDao(): MovementDao
    abstract fun locationDao(): LocationDao
    abstract fun shoppingDao(): ShoppingDao

    companion object {
        const val NAME = "pantry_loop.db"

        /**
         * Adds categories, the category on a food, and the from/to location on a
         * movement. Existing rows keep their data; nothing is dropped.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories` (" +
                        "`id` TEXT NOT NULL, `key` TEXT, `name` TEXT, `sortOrder` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL("ALTER TABLE `foods` ADD COLUMN `categoryId` TEXT")
                db.execSQL("ALTER TABLE `movements` ADD COLUMN `fromLocationId` TEXT")
                db.execSQL("ALTER TABLE `movements` ADD COLUMN `toLocationId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_foods_categoryId` ON `foods` (`categoryId`)")
            }
        }

        /** Adds the lot source, so a leftover is a lot with a source (DEC-022). */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `lots` ADD COLUMN `source` TEXT NOT NULL DEFAULT 'PURCHASE'")
            }
        }

        /**
         * Adds the workspace, the workspace scope and the sync columns every
         * synchronised row needs (version, and a tombstone where one was
         * missing). Existing data joins the one local workspace; nothing is lost.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workspaces` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`version` INTEGER NOT NULL DEFAULT 0, `deletedAt` INTEGER, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO `workspaces` " +
                        "(`id`, `name`, `type`, `createdAt`, `updatedAt`, `version`) VALUES " +
                        "('$LOCAL_WORKSPACE_ID', 'Personal', 'personal', " +
                        "strftime('%s','now') * 1000, strftime('%s','now') * 1000, 0)",
                )
                val tables = listOf(
                    "categories", "foods", "lots", "movements", "locations", "shopping_lists", "shopping_items",
                )
                tables.forEach { table ->
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `workspaceId` TEXT NOT NULL DEFAULT '$LOCAL_WORKSPACE_ID'")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `version` INTEGER NOT NULL DEFAULT 0")
                }
                db.execSQL("ALTER TABLE `movements` ADD COLUMN `clientMutationId` TEXT")
                db.execSQL("ALTER TABLE `shopping_lists` ADD COLUMN `deletedAt` INTEGER")
            }
        }

        /**
         * Adds the outbox watermark to movements. Existing movements are treated
         * as already acknowledged: they predate any server, so there is nothing
         * for a sync to send about them.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `movements` ADD COLUMN `syncedAt` INTEGER")
            }
        }

        /**
         * Archiving for places and categories, and the place names snapshotted on
         * movements so history survives a place being archived or renamed.
         */
        /**
         * Adds the leftover's own dates (DEC-032, DEC-033): the day it was cooked and
         * the shelf life it keeps for. Both are nullable, so every existing lot keeps
         * its rows and reads as a purchase with no made-on day, which is what it was.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `lots` ADD COLUMN `madeOn` TEXT")
                db.execSQL("ALTER TABLE `lots` ADD COLUMN `shelfLifeDays` INTEGER")
            }
        }

        /**
         * A place may carry its own reminder window (DEC-042). Nullable and with no
         * default, so every place that exists reads as "inherit the window in
         * settings", which is exactly what it did before the column.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `locations` ADD COLUMN `windowDays` INTEGER")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `deletedAt` INTEGER")
                db.execSQL("ALTER TABLE `locations` ADD COLUMN `deletedAt` INTEGER")
                db.execSQL("ALTER TABLE `movements` ADD COLUMN `fromLocationName` TEXT")
                db.execSQL("ALTER TABLE `movements` ADD COLUMN `toLocationName` TEXT")
            }
        }

        fun build(context: Context, name: String = NAME): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
                    MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8,
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // A fresh install starts in its own local workspace, with no
                        // account and no network (DEC-007, DEC-013).
                        val now = System.currentTimeMillis()
                        db.execSQL(
                            "INSERT OR IGNORE INTO `workspaces` " +
                                "(`id`, `name`, `type`, `createdAt`, `updatedAt`, `version`) VALUES " +
                                "('$LOCAL_WORKSPACE_ID', 'Personal', 'personal', $now, $now, 0)",
                        )
                    }
                })
                // No fallbackToDestructiveMigration: a schema change that ships
                // without its migration must fail loudly, in front of whoever is
                // testing it, rather than drop every table and start empty in front
                // of someone whose pantry is in there (DEC-049).
                .build()
    }
}
