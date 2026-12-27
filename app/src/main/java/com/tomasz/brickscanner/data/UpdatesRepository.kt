package com.tomasz.brickscanner.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

private const val RELEASES_API = "https://api.github.com/repos/notoco/brickid-android/releases?per_page=10"
const val UPDATE_CHECK_MAX_AGE_MS = 24 * 60 * 60 * 1000L

@Serializable
data class ReleaseInfo(val version: String, val notes: String, val url: String? = null, val size: Long? = null)

// New versions: GitHub is asked at most once a day, and one tap downloads
// and installs the new one (UpdateInstaller.kt) — same mechanism as
// Tuneport's updates.js + Updates.java.
class UpdatesRepository(context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheFile = File(context.filesDir, "update_releases.json")

    fun cached(): List<ReleaseInfo> =
        runCatching { json.decodeFromString<List<ReleaseInfo>>(cacheFile.readText()) }.getOrDefault(emptyList())

    suspend fun refresh(): List<ReleaseInfo> = withContext(Dispatchers.IO) {
        val releases = fetch()
        runCatching { cacheFile.writeText(json.encodeToString(releases)) }
        releases
    }

    private fun fetch(): List<ReleaseInfo> {
        val request = Request.Builder().url(RELEASES_API).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub releases failed: ${response.code}")
            val body = response.body?.string() ?: return emptyList()
            val releases = json.decodeFromString<List<GithubRelease>>(body)
            return releases.filter { !it.draft && !it.prerelease }.map { release ->
                val apk = release.assets.firstOrNull { it.name.endsWith(".apk") }
                ReleaseInfo(
                    version = release.tag_name.removePrefix("v"),
                    notes = release.body.orEmpty(),
                    url = apk?.browser_download_url,
                    size = apk?.size
                )
            }
        }
    }
}

// a.b.c compared component by component, numerically — the first differing
// part decides, like Tuneport's own newerThan().
fun isNewerVersion(one: String, other: String): Boolean {
    val a = one.split(".").map { it.toIntOrNull() ?: 0 }
    val b = other.split(".").map { it.toIntOrNull() ?: 0 }
    for (index in 0..2) {
        val x = a.getOrElse(index) { 0 }
        val y = b.getOrElse(index) { 0 }
        if (x != y) return x > y
    }
    return false
}

@Serializable
private data class GithubRelease(
    val tag_name: String,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GithubAsset> = emptyList()
)

@Serializable
private data class GithubAsset(val name: String, val browser_download_url: String, val size: Long = 0)
