package com.tomasz.brickscanner.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

private const val REPO_API = "https://api.github.com/repos/le0pard/lego-scanner/contents/src/lib/data"
private const val REPO_RAW_BASE = "https://raw.githubusercontent.com/le0pard/lego-scanner/main/src/lib"
private const val CACHE_MAX_AGE_MS = 24 * 60 * 60 * 1000L

// Bump whenever the parsing logic changes shape — a cache written by an
// older, buggy parser (e.g. the flat-array assumption that silently
// produced an empty catalog) must never be read back as if it were valid.
private const val CACHE_VERSION = 2

/**
 * Blind-bag Collectible Minifigure identification: LEGO prints a small Data
 * Matrix code on the box bottom (Series 25+) that a community project
 * (github.com/le0pard/lego-scanner, MIT license) has cracked and cataloged
 * per series/theme. We don't ship that catalog in the app — it grows with
 * every new series — we fetch it and cache it locally instead, refreshing
 * at most once a day so scanning still works offline in between.
 */
class MinifigCatalogRepository(context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheFile = File(context.filesDir, "minifig_catalog.json")

    // Data Matrix code -> (matched figure, series/theme label).
    // Written from Dispatchers.IO, read from the main thread (and from the
    // ML Kit analyzer threads) — @Volatile keeps concurrent readers from
    // seeing a stale value.
    @Volatile
    private var index: Map<String, Pair<MinifigCatalogEntry, String>>? = null

    private val lock = Mutex()

    suspend fun getIndex(forceRefresh: Boolean = false): Map<String, Pair<MinifigCatalogEntry, String>> {
        index?.let { if (!forceRefresh) return it }
        // Double-checked: two concurrent callers must not both fetch the
        // catalog (wasteful network) or write the in-memory index twice.
        return lock.withLock {
            index?.let { if (!forceRefresh) return it }
            withContext(Dispatchers.IO) {
                val cached = if (!forceRefresh && isCacheFresh()) {
                    runCatching { json.decodeFromString<CacheFile>(cacheFile.readText()) }
                        .getOrNull()
                        ?.takeIf { it.version == CACHE_VERSION }
                        ?.entries
                } else {
                    null
                }
                val entries = cached ?: fetchAll().also { fresh ->
                    runCatching { cacheFile.writeText(json.encodeToString(CacheFile(CACHE_VERSION, fresh))) }
                }
                val map = mutableMapOf<String, Pair<MinifigCatalogEntry, String>>()
                entries.forEach { cached ->
                    cached.entry.identifiers.forEach { id -> map[id.code] = cached.entry to cached.series }
                }
                index = map
                map
            }
        }
    }

    fun imageUrl(entry: MinifigCatalogEntry): String = "$REPO_RAW_BASE${entry.imagePath}"

    private fun isCacheFresh(): Boolean =
        cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() < CACHE_MAX_AGE_MS

    private fun fetchAll(): List<CachedEntry> =
        listCatalogFiles().flatMap { name ->
            val file = fetchFile(name)
            val seriesLabel = file?.displayName ?: name.removeSuffix(".json")
            file?.minifigures.orEmpty().map { CachedEntry(it, seriesLabel) }
        }

    private fun listCatalogFiles(): List<String> {
        val request = Request.Builder().url(REPO_API).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub listing failed: ${response.code}")
            val body = response.body?.string() ?: return emptyList()
            val listing = json.decodeFromString<List<GithubContentEntry>>(body)
            return listing.filter { it.name.endsWith(".json") }.map { it.name }
        }
    }

    private fun fetchFile(name: String): MinifigCatalogFile? {
        val request = Request.Builder().url("$REPO_RAW_BASE/data/$name").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return runCatching { json.decodeFromString<MinifigCatalogFile>(body) }.getOrNull()
        }
    }
}

@Serializable
private data class GithubContentEntry(val name: String)

@Serializable
private data class CachedEntry(val entry: MinifigCatalogEntry, val series: String)

@Serializable
private data class CacheFile(val version: Int, val entries: List<CachedEntry>)
