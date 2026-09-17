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
    val savedAt: Long,
    // Absolute path to a PDF downloaded straight from the instructions
    // source's own page (via the WebView's download listener) — lets the
    // Saved Instructions screen open it straight from disk with no
    // connection needed. Null until the user actually downloads one.
    val localPdfPath: String? = null
)
