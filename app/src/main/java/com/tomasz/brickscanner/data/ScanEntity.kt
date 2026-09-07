package com.tomasz.brickscanner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scans",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["category"])
    ]
)
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val category: String,
    val imagePath: String,
    val topResultId: String?,
    val topResultName: String?,
    val topResultScore: Double?,
    val resultsJson: String,
    val colorsJson: String = "[]",
    val boundingBoxScore: Double? = null,
    // Null for scans saved before this column existed — feedback UI hides
    // itself for those since the API requires a listing_id to attribute it.
    val listingId: String? = null
)
