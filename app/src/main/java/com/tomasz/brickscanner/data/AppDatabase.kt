package com.tomasz.brickscanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE scans ADD COLUMN colorsJson TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE scans ADD COLUMN boundingBoxScore REAL")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `favorites` (
                `key` TEXT NOT NULL PRIMARY KEY,
                `itemId` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `imgUrl` TEXT NOT NULL,
                `category` TEXT,
                `type` TEXT,
                `url` TEXT,
                `addedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(entities = [ScanEntity::class, FavoriteEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "brickscan.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    // Last-resort safety net only — every real schema change from
                    // here on should get its own Migration above so local scan
                    // history survives updates instead of being wiped.
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
