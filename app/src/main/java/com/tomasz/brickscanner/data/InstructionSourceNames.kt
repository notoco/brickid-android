package com.tomasz.brickscanner.data

// Canonical list of known building-instructions sources, in the original
// research-priority order. Lives in the data layer (not ui/InstructionSources.kt,
// which builds the actual URLs) so SettingsRepository can default to it
// without the data layer depending on ui.
val ALL_INSTRUCTION_SOURCES: List<String> = listOf(
    "LEGO", "Rebrickable", "BrickInstructions", "Brickset", "BrickOwl", "ToysPeriod", "Let's Build It Again", "Peeron", "WorldBricks"
)
