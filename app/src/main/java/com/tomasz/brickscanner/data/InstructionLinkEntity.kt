package com.tomasz.brickscanner.data

import androidx.room.Entity

// One saved instructions page per set — re-saving (star toggled on a
// different source for the same setId) replaces the previous pick, since
// there's only ever one "the instructions I found for this set" at a time.
@Entity(tableName = "instruction_links", primaryKeys = ["setId"])
data class InstructionLinkEntity(
    val setId: String,
    val url: String,
    val sourceName: String,
    val title: String,
    val savedAt: Long
)
