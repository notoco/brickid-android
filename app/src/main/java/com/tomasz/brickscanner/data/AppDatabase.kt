package com.tomasz.brickscanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ScanEntity::class, FavoriteEntity::class, InstructionLinkEntity::class],
    version = 7,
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

        // v5 ships no schema change on its own — the change between 5 and 6
        // is the sort/filter indexes added to scans (timestamp, category) and
        // favorites (addedAt). Purely additive, so this is safe against a
        // partially-applied migration.
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_scans_timestamp ON scans(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_scans_category ON scans(category)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_favorites_addedAt ON favorites(addedAt)")
            }
        }

        // Offline instructions: a PDF downloaded from the source page itself
        // gets recorded alongside the saved link so it can be opened without
        // a connection next time.
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE instruction_links ADD COLUMN localPdfPath TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "brickscan.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    // Safety net limited to versions older than the v1.3.x
                    // baseline (4) — anything >= 4 must have an explicit
                    // Migration, or Room fails loudly instead of silently
                    // wiping user history/favorites.
                    .fallbackToDestructiveMigrationFrom(1, 2, 3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
