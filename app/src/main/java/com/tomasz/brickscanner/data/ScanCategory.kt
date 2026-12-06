package com.tomasz.brickscanner.data

enum class ScanCategory {
    AUTO,
    PARTS,
    SETS,
    FIGS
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

// A set searched by number carries no photo of its own, but the BrickLink
// catalog image is deterministic — fall back to the CDN thumbnail when we
// only have the set number ("76217-1", or a bare "76217" which BrickLink
// serves as the -1 variant). Returns "" for anything that isn't a set, so
// callers can keep on showing their placeholder.
//
// BrickLink switched this CDN path from .jpg to .png at some point after
// this was first written (verified live: the old .jpg URL now 404s across
// every set checked) — .png is the current live format.
fun bricklinkItemImageUrl(itemType: String?, itemId: String): String {
    if (itemType != "set") return ""
    val fullId = if (itemId.matches(Regex("""\d+-\d+"""))) itemId else "$itemId-1"
    return "https://img.bricklink.com/ItemImage/SN/0/$fullId.png"
}
