package com.tomasz.brickscanner.data

enum class ScanCategory(val endpoint: String) {
    AUTO("auto"),
    PARTS("parts"),
    SETS("sets"),
    FIGS("figs")
}

// Maps the brickognize API's per-item "type" field ("part"/"set"/"fig"/...)
// to our own category enum — used to filter history/favorites by what an
// item actually is, not by which scan mode found it (most scans use Auto).
fun itemTypeToCategory(type: String?): ScanCategory? = when (type) {
    "part" -> ScanCategory.PARTS
    "set" -> ScanCategory.SETS
    "fig" -> ScanCategory.FIGS
    else -> null
}
