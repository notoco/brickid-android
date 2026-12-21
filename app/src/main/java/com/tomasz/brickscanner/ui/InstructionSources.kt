package com.tomasz.brickscanner.ui

import android.net.Uri
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES

// Every source keys its pages off nothing but the set number, so the whole
// picker can be built straight from a setId — no need to first land on
// BrickLink (or any other page) just to get a jumping-off point.
//
// Keyed by source display name (matching data.ALL_INSTRUCTION_SOURCES) so
// Settings can store a user-chosen order/visibility list (just the names)
// without duplicating URL logic.
private val SOURCE_URL_BUILDERS: Map<String, (bareSetNumber: String, setId: String) -> String> = mapOf(
    // Goes through LEGO's own search-results page rather than guessing the
    // direct /building-instructions/<number> product URL is reliable for
    // every set — the search page is what we actually verified live
    // (typing a set number there and clicking "View Instructions").
    "LEGO" to { bare, _ -> "https://www.lego.com/en-us/service/building-instructions/search-results?searchString=${Uri.encode(bare)}&page=1" },
    "Rebrickable" to { _, setId -> "https://rebrickable.com/instructions/${Uri.encode(setId)}/" },
    // This site keys pages by the bare set number, no "-1"/"-2" variant
    // suffix (unlike BrickLink/Rebrickable).
    "BrickInstructions" to { bare, _ -> "https://lego.brickinstructions.com/lego_instructions/set/${Uri.encode(bare)}/" },
    "Brickset" to { _, setId -> "https://brickset.com/sets/${Uri.encode(setId)}" },
    "BrickOwl" to { bare, _ -> "https://www.brickowl.com/search/catalog?query=${Uri.encode(bare)}" },
    "ToysPeriod" to { bare, _ -> "https://www.toysperiod.com/lego-set-reference/search-results/?keywords=${Uri.encode(bare)}#sets_list" },
    "Let's Build It Again" to { bare, _ -> "https://letsbuilditagain.com/lego-instructions-search.php?q=${Uri.encode(bare)}" },
    // A fan-run scan archive from the early 2000s, strongest for vintage sets
    // (verified live with a real 1968 set — many current sources have
    // nothing that old). No HTTPS support at all on their end (see the
    // cleartext exception in network_security_config.xml) and a miss just
    // falls back to their library's main index instead of a clean 404, same
    // as several of the sources above.
    "Peeron" to { bare, _ -> "http://www.peeron.com/scans/${Uri.encode(bare)}/" },
    // A large, actively-maintained instructions+catalog library (449 search-
    // result pages at last check, 1961 through present) — verified live with
    // a real, popular PDF (5959 downloads) for the same 1968 set used to
    // verify Peeron above. No simple per-set URL (the real page embeds a
    // name slug and a 100-number range bucket neither of which we have), so
    // this links to their search results instead, same as the "LEGO" and
    // "ToysPeriod" sources above.
    "WorldBricks" to { bare, _ -> "https://www.worldbricks.com/en/all.html?cm=0&cid=0&search=${Uri.encode(bare)}" }
)

// [order] is the user's chosen, filtered subset+priority (from Settings);
// defaults to every source, unfiltered.
fun instructionSources(setId: String, order: List<String> = ALL_INSTRUCTION_SOURCES): List<Pair<String, String>> {
    val bareSetNumber = setId.substringBefore("-")
    return order.mapNotNull { name -> SOURCE_URL_BUILDERS[name]?.let { name to it(bareSetNumber, setId) } }
}

// Same LEGO building-instructions page as the "LEGO" source above, but meant
// to be opened in the device's own browser (ACTION_VIEW) instead of the
// in-app WebView — logging into a LEGO account there sticks in that
// browser's normal persistent session, unlike our WebView's separate cookie
// jar which would ask for a fresh login every time.
fun legoBuilderUrl(setId: String): String {
    val bareSetNumber = setId.substringBefore("-")
    return "https://www.lego.com/en-us/service/building-instructions/search-results?searchString=${Uri.encode(bareSetNumber)}&page=1"
}

// Floats the most recently used source to the front of the picker (if it's
// present at all), keeping everything else in the user's configured order —
// picking the same source again, the common case, means one less scroll next
// time without touching the actual Settings-configured priority.
fun withLastUsedFirst(order: List<String>, lastUsed: String?): List<String> =
    if (lastUsed != null && lastUsed in order) listOf(lastUsed) + (order - lastUsed) else order

// Short display name for the "saved instructions" star/checkmark — derived
// from the host so it stays in sync automatically as sources get opened,
// without threading a separate source-name string through every call site.
fun sourceLabelFor(url: String): String {
    val host = Uri.parse(url).host.orEmpty().removePrefix("www.")
    return when {
        host == "rebrickable.com" -> "Rebrickable"
        host == "brickset.com" -> "Brickset"
        host == "brickowl.com" -> "BrickOwl"
        host.endsWith("brickinstructions.com") -> "BrickInstructions"
        host == "lego.com" -> "LEGO"
        host == "toysperiod.com" -> "ToysPeriod"
        host == "letsbuilditagain.com" -> "Let's Build It Again"
        host == "bricklink.com" -> "BrickLink"
        host == "peeron.com" -> "Peeron"
        host == "worldbricks.com" -> "WorldBricks"
        else -> host
    }
}
