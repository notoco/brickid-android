package com.tomasz.brickscanner.data

/**
 * Builds a BrickLink "Wanted List" XML — the format BrickLink's own
 * Wanted List → Upload accepts. No color field: favorites don't carry the
 * molded color of the matched item, only the prediction's guessed color at
 * scan time, which isn't the same thing and would be misleading here.
 */
fun buildWantedListXml(favorites: List<FavoriteEntity>, itemQtys: Map<String, Int> = emptyMap()): String {
    val items = favorites.mapNotNull { fav ->
        val itemType = when (fav.type) {
            "part" -> "P"
            "set" -> "S"
            "fig" -> "M"
            else -> null
        } ?: return@mapNotNull null
        """
        |  <ITEM>
        |    <ITEMTYPE>$itemType</ITEMTYPE>
        |    <ITEMID>${escapeXml(fav.itemId)}</ITEMID>
        |    <MINQTY>${itemQtys[fav.itemId] ?: 1}</MINQTY>
        |    <REMARKS>${escapeXml(fav.name)}</REMARKS>
        |  </ITEM>
        """.trimMargin()
    }
    return buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<INVENTORY>\n")
        items.forEach { append(it); append("\n") }
        append("</INVENTORY>\n")
    }
}

private fun escapeXml(s: String): String = s
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&apos;")
