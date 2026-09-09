package com.tomasz.brickscanner.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

    suspend fun addPart(id: String, name: String, imgUrl: String) {
        context.collectionDataStore.edit { prefs ->
            val current = decode(prefs[Keys.STATE])
            if (current.parts.any { it.id == id }) return@edit
            prefs[Keys.STATE] = json.encodeToString(
                current.copy(parts = current.parts + CollectedPart(id, name, imgUrl, System.currentTimeMillis()))
            )
        }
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
}