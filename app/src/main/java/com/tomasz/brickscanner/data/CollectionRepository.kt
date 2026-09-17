package com.tomasz.brickscanner.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

// Everything the user "collects": blind-bag minifigures (auto-added when a
// box code is recognized, each repeat bumping the qty) and parts they want to
// gather. Stored as a single JSON blob in DataStore — deliberately NOT a Room
// table, so a schema-bumping migration isn't required (and the collection
// keeps working across installs/restores of older DBs).
@Serializable
data class CollectedMinifig(
    val slug: String,
    val name: String,
    val imgUrl: String,
    val series: String,
    val qty: Int = 1,
    val firstSeenAt: Long,
    // Items collected from a normal scan (not the blind-bag catalog) carry
    // their item type and (usually) an external-site link so the collection
    // row can show the same actions as elsewhere.
    val type: String? = null,
    val url: String? = null
)

@Serializable
data class CollectedPart(
    val id: String,
    val name: String,
    val imgUrl: String,
    val addedAt: Long
)

@Serializable
data class CollectionState(
    val minifigs: List<CollectedMinifig> = emptyList(),
    val parts: List<CollectedPart> = emptyList()
)

private val Context.collectionDataStore by preferencesDataStore(name = "collection")

class CollectionRepository(private val context: Context) {
    private object Keys {
        val STATE = stringPreferencesKey("state")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val state: Flow<CollectionState> =
        context.collectionDataStore.data.map { decode(it[Keys.STATE]) }

suspend fun upsertMinifig(
    slug: String,
    name: String,
    imgUrl: String,
    series: String,
    type: String? = null,
    url: String? = null
) {
    context.collectionDataStore.edit { prefs ->
        val current = decode(prefs[Keys.STATE])
        val minifigs = current.minifigs.toMutableList()
        val index = minifigs.indexOfFirst { it.slug == slug }
        if (index >= 0) {
            minifigs[index] = minifigs[index].copy(qty = minifigs[index].qty + 1)
        } else {
            minifigs += CollectedMinifig(slug, name, imgUrl, series, 1, System.currentTimeMillis(), type, url)
        }
        prefs[Keys.STATE] = json.encodeToString(current.copy(minifigs = minifigs))
    }
}

    suspend fun setMinifigQty(slug: String, qty: Int) {
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            val minifigs = current.minifigs.toMutableList()
            val index = minifigs.indexOfFirst { it.slug == slug }
            if (index >= 0) minifigs[index] = minifigs[index].copy(qty = qty.coerceAtLeast(1))
            prefs[Keys.STATE] = json.encodeToString(current.copy(minifigs = minifigs))
        }
    }

    suspend fun removeMinifig(slug: String) {
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            prefs[Keys.STATE] = json.encodeToString(
                current.copy(minifigs = current.minifigs.filterNot { it.slug == slug })
            )
        }
    }

    // Re-add a removed figure as-is (used by the "cofnij" banner) — never
    // bumps the quantity the way upsertMinifig does for repeated scans.
    suspend fun restoreMinifig(figure: CollectedMinifig) {
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            if (current.minifigs.any { it.slug == figure.slug }) return@edit
            prefs[Keys.STATE] = json.encodeToString(
                current.copy(minifigs = current.minifigs + figure)
            )
        }
    }

    suspend fun restorePart(part: CollectedPart) {
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            if (current.parts.any { it.id == part.id }) return@edit
            prefs[Keys.STATE] = json.encodeToString(
                current.copy(parts = current.parts + part)
            )
        }
    }

    // Returns whether it was actually added (false when [id] was already on
    // the list) — the bulk importer below counts on this to report how many
    // rows were genuinely new versus already-collected duplicates.
    suspend fun addPart(id: String, name: String, imgUrl: String): Boolean {
        var added = false
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            if (current.parts.any { it.id == id }) return@edit
            added = true
            prefs[Keys.STATE] = json.encodeToString(
                current.copy(parts = current.parts + CollectedPart(id, name, imgUrl, System.currentTimeMillis()))
            )
        }
        return added
    }

    // Bulk import from an external tool (BrickLink XML / Rebrickable CSV) —
    // skips a slug already on the list instead of bumping its qty like
    // upsertMinifig does for repeat scans, since the import file's own
    // quantity column is the source of truth here, not a count of sightings.
    suspend fun importMinifig(
        slug: String,
        name: String,
        imgUrl: String,
        series: String,
        qty: Int,
        type: String?,
        url: String?
    ): Boolean {
        var added = false
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            if (current.minifigs.any { it.slug == slug }) return@edit
            added = true
            val minifigs = current.minifigs +
                CollectedMinifig(slug, name, imgUrl, series, qty.coerceAtLeast(1), System.currentTimeMillis(), type, url)
            prefs[Keys.STATE] = json.encodeToString(current.copy(minifigs = minifigs))
        }
        return added
    }

    suspend fun removePart(id: String) {
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            prefs[Keys.STATE] = json.encodeToString(
                current.copy(parts = current.parts.filterNot { it.id == id })
            )
        }
    }

    // Snapshot / replace the whole state — used by the backup (the collection
    // is a DataStore JSON blob, so it can't ride along in the Room tables).
    suspend fun snapshot(): CollectionState = state.first()

    suspend fun replace(new: CollectionState) {
        context.collectionDataStore.edit { prefs ->
            prefs[Keys.STATE] = json.encodeToString(new)
        }
    }

    private fun decode(raw: String?): CollectionState =
        raw?.let { runCatching { json.decodeFromString<CollectionState>(it) }.getOrNull() }
            ?: CollectionState()

    // Bring in an existing inventory from BrickLink (its "wanted list"/set or
    // part inventory XML — the same schema buildWantedListXml produces, so a
    // file exported from BrickLink or re-exported from Rebrickable as
    // BrickLink XML both work) or from a Rebrickable Set/Part List CSV
    // export. Purely additive: an id already in the collection is left
    // untouched rather than overwritten, so importing twice (or importing
    // after already scanning some of the same sets) is harmless.
    suspend fun importFromFile(uri: Uri): ImportResult {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Cannot read file")
        val items = if (text.trimStart().startsWith("<")) parseBrickLinkXml(text) else parseCollectionCsv(text)
        var added = 0
        var skipped = 0
        items.forEach { item ->
            val wasAdded = when (item.itemType.uppercase()) {
                "S" -> importMinifig(
                    slug = item.itemId,
                    name = item.name?.takeIf { it.isNotBlank() } ?: item.itemId,
                    imgUrl = bricklinkItemImageUrl("set", item.itemId),
                    series = "",
                    qty = item.qty,
                    type = "set",
                    url = null
                )
                "M" -> importMinifig(
                    slug = item.itemId,
                    name = item.name?.takeIf { it.isNotBlank() } ?: item.itemId,
                    imgUrl = "",
                    series = "",
                    qty = item.qty,
                    type = "fig",
                    url = null
                )
                "P" -> addPart(item.itemId, item.name?.takeIf { it.isNotBlank() } ?: item.itemId, "")
                else -> null
            }
            when (wasAdded) {
                true -> added++
                false -> skipped++
                null -> {}
            }
        }
        return ImportResult(added, skipped)
    }
}

data class ImportResult(val added: Int, val skipped: Int)

private data class ImportedItem(val itemType: String, val itemId: String, val qty: Int, val name: String?)

// BrickLink's item-type letters: S(et), P(art), M(inifig) — the only three
// this app tracks in the collection; anything else (books, gear, boxes…) is
// silently skipped.
private fun parseBrickLinkXml(text: String): List<ImportedItem> {
    val parser = Xml.newPullParser()
    parser.setInput(StringReader(text))
    val items = mutableListOf<ImportedItem>()
    var currentTag: String? = null
    var itemType: String? = null
    var itemId: String? = null
    var qty = 1
    var remarks: String? = null
    var eventType = parser.eventType
    while (eventType != XmlPullParser.END_DOCUMENT) {
        when (eventType) {
            XmlPullParser.START_TAG -> {
                currentTag = parser.name
                if (currentTag.equals("ITEM", ignoreCase = true)) {
                    itemType = null; itemId = null; qty = 1; remarks = null
                }
            }
            XmlPullParser.TEXT -> {
                val value = parser.text?.trim().orEmpty()
                if (value.isNotEmpty()) {
                    when (currentTag?.uppercase()) {
                        "ITEMTYPE" -> itemType = value
                        "ITEMID" -> itemId = value
                        "MINQTY", "QTY" -> qty = value.toIntOrNull() ?: 1
                        "REMARKS" -> remarks = value
                    }
                }
            }
            XmlPullParser.END_TAG -> {
                if (parser.name.equals("ITEM", ignoreCase = true)) {
                    val type = itemType
                    val id = itemId
                    if (type != null && id != null) items += ImportedItem(type, id, qty, remarks)
                }
                currentTag = null
            }
        }
        eventType = parser.next()
    }
    return items
}

// Rebrickable Set/Part List CSV: flexible column order, headers matched
// loosely ("Set Number"/"Part"/"Quantity"/"Name" and close variants) per
// Rebrickable's own documented import rules.
private fun parseCollectionCsv(text: String): List<ImportedItem> {
    val lines = text.lines().filter { it.isNotBlank() }
    if (lines.isEmpty()) return emptyList()
    val header = splitCsvLine(lines.first()).map { it.trim().lowercase() }
    val setIdx = header.indexOfFirst { it == "set" || it == "set number" || (it.contains("set") && it.contains("number")) }
    val partIdx = header.indexOfFirst { it == "part" || it == "part number" }
    val qtyIdx = header.indexOfFirst { it == "qty" || it.contains("quantity") }
    val nameIdx = header.indexOfFirst { it == "name" }
    if (setIdx < 0 && partIdx < 0) return emptyList()
    return lines.drop(1).mapNotNull { line ->
        val cols = splitCsvLine(line)
        val qty = qtyIdx.takeIf { it >= 0 }?.let { cols.getOrNull(it)?.trim()?.toIntOrNull() } ?: 1
        val name = nameIdx.takeIf { it >= 0 }?.let { cols.getOrNull(it)?.trim() }
        when {
            setIdx >= 0 -> cols.getOrNull(setIdx)?.trim()?.takeIf { it.isNotBlank() }
                ?.let { ImportedItem("S", it, qty, name) }
            else -> cols.getOrNull(partIdx)?.trim()?.takeIf { it.isNotBlank() }
                ?.let { ImportedItem("P", it, qty, name) }
        }
    }
}

private fun splitCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    for (c in line) {
        when {
            c == '"' -> inQuotes = !inQuotes
            c == ',' && !inQuotes -> {
                result += current.toString()
                current.clear()
            }
            else -> current.append(c)
        }
    }
    result += current.toString()
    return result
}