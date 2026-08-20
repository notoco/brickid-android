package com.tomasz.brickscanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ScanEntity::class, FavoriteEntity::class], version = 4, exportSchema = false)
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
                    // Schema version 4 (shipped in v1.3.x) is now the fixed
                    // baseline: with real history + favorites on the device
                    // and a backup/restore feature to protect them, any
                    // future schema bump must ship a proper Migration(4, 5)
                    // etc. above — this destructive fallback stays only as a
                    // last-resort safety net, not the primary path.
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
