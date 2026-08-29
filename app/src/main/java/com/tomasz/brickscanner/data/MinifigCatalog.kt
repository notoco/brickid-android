package com.tomasz.brickscanner.data

import kotlinx.serialization.Serializable

@Serializable
data class MinifigIdentifier(
    val code: String,
    val factory: String? = null,
    val year: String? = null
)

// Matches the schema of github.com/le0pard/lego-scanner's src/lib/data/*.json
// files (MIT-licensed) — one entry per blind-bag minifigure, with the set of
// Data Matrix codes (one per factory/production batch) that box can print.
@Serializable
data class MinifigCatalogEntry(
    val slug: String,
    val name: String,
    val imagePath: String,
    val identifiers: List<MinifigIdentifier> = emptyList()
)

// Each data file is an object wrapping the actual entry list — NOT a bare
// array — verified directly against the raw JSON (a summarized fetch of the
// README/file made it look like a flat array; it isn't).
@Serializable
data class MinifigCatalogFile(
    val series: String,
    val displayName: String? = null,
    val minifigures: List<MinifigCatalogEntry> = emptyList()
)
