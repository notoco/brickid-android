package com.tomasz.brickscanner.data

// Canonical list of known buy/offers sources, in default priority order.
// Lives in the data layer (not ui/BuySources.kt, which builds the actual
// URLs) so SettingsRepository can default to it without the data layer
// depending on ui.
val ALL_BUY_SOURCES: List<String> = listOf(
    "Allegro", "OLX", "eBay", "Google Shopping", "BrickOwl"
)