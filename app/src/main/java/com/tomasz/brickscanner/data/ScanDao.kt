package com.tomasz.brickscanner.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {
    @Query("SELECT * FROM scans ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ScanEntity>>

    @Query("SELECT * FROM scans ORDER BY timestamp DESC")
    suspend fun getAll(): List<ScanEntity>

    @Insert
    suspend fun insert(scan: ScanEntity): Long

    @Insert
    suspend fun insertAll(scans: List<ScanEntity>)

    @Delete
    suspend fun delete(scan: ScanEntity)

    @Query("DELETE FROM scans WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: Set<Long>)

    @Query("SELECT imagePath FROM scans")
    suspend fun getAllImagePaths(): List<String>

    @Query("DELETE FROM scans")
    suspend fun clearAll()

    /**
     * Stamps the just-recorded "set search" entry with the set image and/or a
     * better name once the WebView page actually finished loading (we don't
     * know those at the moment the search is confirmed). Only touches the
     * still-image-less entry for that set so it can't clobber a real scan.
     */
    @Query(
        "UPDATE scans SET imagePath = COALESCE(:imageUrl, imagePath), " +
            "topResultName = COALESCE(:name, topResultName) " +
            "WHERE category = 'SETS' AND topResultId = :setNumber AND imagePath = ''"
    )
    suspend fun stampSetSearch(setNumber: String, imageUrl: String?, name: String?)
}
