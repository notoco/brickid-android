package com.tomasz.brickscanner.ui

import android.net.Uri

// Buy/offers search pages for a set — keyed only by the bare set number, so
// the picker works straight from a setId (no catalogue lookup needed), just
// like the instruction sources.
private val BUY_URL_BUILDERS: Map<String, (bareSetNumber: String) -> String> = mapOf(
    "Allegro" to { bare -> "https://allegro.pl/listing?string=${Uri.encode("LEGO $bare")}" },
    // OLX paths url-encode spaces as hyphens, e.g. /oferty/q-lego-6698/
    "OLX" to { bare -> "https://www.olx.pl/oferty/q-${olxQuery("LEGO $bare")}/" },
    "eBay" to { bare -> "https://www.ebay.pl/sch/i.html?_nkw=${Uri.encode("LEGO $bare")}" },
    "Google Shopping" to { bare -> "https://www.google.com/search?tbm=shop&q=${Uri.encode("LEGO $bare")}" }
)

private fun olxQuery(query: String) =
    query.lowercase().trim().replace(Regex("\\s+"), "-")

fun buySources(setId: String): List<Pair<String, String>> {
    val bareSetNumber = setId.substringBefore("-")
    return BUY_URL_BUILDERS.mapNotNull { (name, builder) ->
        name to builder(bareSetNumber)
    }
}