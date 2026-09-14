package com.tomasz.brickscanner.ui

import android.net.Uri
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES

// Buy/offers search pages for a raw query string — keyed so the picker works
// straight from any search text (no catalogue lookup needed), just like the
// instruction sources. BrickOwl's catalog search covers parts, sets and
// instructions all in one.
private val BUY_URL_BUILDERS: Map<String, (query: String) -> String> = mapOf(
    "Allegro" to { q -> "https://allegro.pl/listing?string=${Uri.encode(q)}" },
    // OLX paths url-encode spaces as hyphens, e.g. /oferty/q-lego-6698/
    "OLX" to { q -> "https://www.olx.pl/oferty/q-${olxQuery(q)}/" },
    "eBay" to { q -> "https://www.ebay.pl/sch/i.html?_nkw=${Uri.encode(q)}" },
    "Google Shopping" to { q -> "https://www.google.com/search?tbm=shop&q=${Uri.encode(q)}" },
    "BrickOwl" to { q -> "https://www.brickowl.com/search/catalog?query=${Uri.encode(q)}" }
)

private fun olxQuery(query: String) =
    query.lowercase().trim().replace(Regex("\\s+"), "-")

// [order] is the user's chosen, filtered subset+priority (from Settings);
// defaults to every source, unfiltered.
fun buySources(setId: String, order: List<String> = ALL_BUY_SOURCES): List<Pair<String, String>> {
    val bareSetNumber = setId.substringBefore("-")
    return buySourcesForQuery("LEGO $bareSetNumber", order)
}

// Same picker, but for a raw search string rather than a set number — e.g. a
// box's EAN/UPC barcode, which marketplaces match far better on its own than
// prefixed with "LEGO" (verified live on Allegro/eBay/Ceneo).
fun buySourcesForQuery(query: String, order: List<String> = ALL_BUY_SOURCES): List<Pair<String, String>> =
    order.mapNotNull { name -> BUY_URL_BUILDERS[name]?.let { name to it(query) } }