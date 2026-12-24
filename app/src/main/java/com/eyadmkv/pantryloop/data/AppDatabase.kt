package com.eyadmkv.pantryloop.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        FoodEntity::class,
        InventoryLotEntity::class,
        InventoryMovementEntity::class,
        StorageLocationEntity::class,
        ShoppingListEntity::class,
        ShoppingListItemEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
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

        fun build(context: Context, name: String = NAME): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
