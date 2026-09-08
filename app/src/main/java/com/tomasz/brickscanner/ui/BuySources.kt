package com.tomasz.brickscanner.ui

import android.net.Uri
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES

// Buy/offers search pages for a set — keyed only by the bare set number, so
// the picker works straight from a setId (no catalogue lookup needed), just
// like the instruction sources. BrickOwl's catalog search covers parts, sets
// and instructions all in one.
private val BUY_URL_BUILDERS: Map<String, (bareSetNumber: String) -> String> = mapOf(
    "Allegro" to { bare -> "https://allegro.pl/listing?string=${Uri.encode("LEGO $bare")}" },
    // OLX paths url-encode spaces as hyphens, e.g. /oferty/q-lego-6698/
    "OLX" to { bare -> "https://www.olx.pl/oferty/q-${olxQuery("LEGO $bare")}/" },
    "eBay" to { bare -> "https://www.ebay.pl/sch/i.html?_nkw=${Uri.encode("LEGO $bare")}" },
    "Google Shopping" to { bare -> "https://www.google.com/search?tbm=shop&q=${Uri.encode("LEGO $bare")}" },
    "BrickOwl" to { bare -> "https://www.brickowl.com/search/catalog?query=${Uri.encode("LEGO $bare")}" }
)

private fun olxQuery(query: String) =
    query.lowercase().trim().replace(Regex("\\s+"), "-")

// [order] is the user's chosen, filtered subset+priority (from Settings);
// defaults to every source, unfiltered.
fun buySources(setId: String, order: List<String> = ALL_BUY_SOURCES): List<Pair<String, String>> {
    val bareSetNumber = setId.substringBefore("-")
    return order.mapNotNull { name -> BUY_URL_BUILDERS[name]?.let { name to it(bareSetNumber) } }
}