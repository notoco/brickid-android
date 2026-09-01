package com.tomasz.brickscanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ScanEntity::class, FavoriteEntity::class, InstructionLinkEntity::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun instructionLinkDao(): InstructionLinkDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        // Schema version 4 (shipped in v1.3.x) is the fixed baseline: with
        // real history + favorites on the device and a backup/restore
        // feature to protect them, every schema bump from here on ships a
        // proper Migration instead of relying on the destructive fallback.
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS instruction_links (
                        setId TEXT NOT NULL PRIMARY KEY,
                        url TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        title TEXT NOT NULL,
                        savedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "brickscan.db"
                )
                    .addMigrations(MIGRATION_4_5)
                    // Last-resort safety net only, not the primary path —
                    // see the migration policy note above.
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
