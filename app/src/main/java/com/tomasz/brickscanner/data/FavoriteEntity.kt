package com.tomasz.brickscanner.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["addedAt"])]
)
data class FavoriteEntity(
    // "type:id", e.g. "part:3001" — ids aren't guaranteed unique across
    // parts/sets/figs, so the type is folded into the key.
    @PrimaryKey val key: String,
    val itemId: String,
    val name: String,
    val imgUrl: String,
    val category: String?,
    val type: String?,
    val url: String?,
    val addedAt: Long
)
