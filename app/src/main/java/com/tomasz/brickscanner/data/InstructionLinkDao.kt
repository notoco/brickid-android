package com.tomasz.brickscanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InstructionLinkDao {
    @Query("SELECT * FROM instruction_links")
    fun observeAll(): Flow<List<InstructionLinkEntity>>

    @Query("SELECT * FROM instruction_links")
    suspend fun getAll(): List<InstructionLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(link: InstructionLinkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(links: List<InstructionLinkEntity>)

    @Query("DELETE FROM instruction_links WHERE setId = :setId")
    suspend fun deleteForSet(setId: String)

    @Query("DELETE FROM instruction_links")
    suspend fun clearAll()
}
