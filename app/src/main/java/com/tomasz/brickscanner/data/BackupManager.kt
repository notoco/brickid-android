package com.tomasz.brickscanner.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
private data class BackupScan(
    val timestamp: Long,
    val category: String,
    val imageFileName: String?,
    val topResultId: String?,
    val topResultName: String?,
    val topResultScore: Double?,
    val resultsJson: String,
    val colorsJson: String,
    val boundingBoxScore: Double?,
    val listingId: String?
)

@Serializable
private data class BackupFavorite(
    val key: String,
    val itemId: String,
    val name: String,
    val imgUrl: String,
    val category: String?,
    val type: String?,
    val url: String?,
    val addedAt: Long
)

@Serializable
private data class BackupInstructionLink(
    val setId: String,
    val url: String,
    val sourceName: String,
    val title: String,
    val savedAt: Long
)

@Serializable
private data class BackupManifest(
    val scans: List<BackupScan>,
    val favorites: List<BackupFavorite>,
    val instructionLinks: List<BackupInstructionLink> = emptyList(),
    val collection: CollectionState? = null,
    val settings: BackupSettings? = null
)

/**
 * Backup is a plain .zip: manifest.json (scan/favorite/instruction-link
 * rows) + images/ (the actual scan photos, so a restore works even after
 * this device's Room DB was wiped by fallbackToDestructiveMigration or
 * after a fresh install).
 */
class BackupManager(
    private val context: Context,
    private val scanDao: ScanDao,
    private val favoriteDao: FavoriteDao,
    private val instructionLinkDao: InstructionLinkDao,
    private val database: AppDatabase,
    private val collectionRepository: CollectionRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend fun export(destination: Uri) {
        val scans = scanDao.getAll()
        val favorites = favoriteDao.getAll()
        val instructionLinks = instructionLinkDao.getAll()
        val collection = collectionRepository.snapshot()
        val settings = settingsRepository.snapshot()

        val manifest = BackupManifest(
            scans = scans.map { scan ->
                val file = File(scan.imagePath)
                BackupScan(
                    timestamp = scan.timestamp,
                    category = scan.category,
                    imageFileName = if (file.exists()) file.name else null,
                    topResultId = scan.topResultId,
                    topResultName = scan.topResultName,
                    topResultScore = scan.topResultScore,
                    resultsJson = scan.resultsJson,
                    colorsJson = scan.colorsJson,
                    boundingBoxScore = scan.boundingBoxScore,
                    listingId = scan.listingId
                )
            },
            favorites = favorites.map {
                BackupFavorite(it.key, it.itemId, it.name, it.imgUrl, it.category, it.type, it.url, it.addedAt)
            },
            instructionLinks = instructionLinks.map {
                BackupInstructionLink(it.setId, it.url, it.sourceName, it.title, it.savedAt)
            },
            collection = collection,
            settings = settings
        )

        val output = context.contentResolver.openOutputStream(destination)
            ?: error("Cannot open destination for writing")
        output.use { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(Json.encodeToString(manifest).toByteArray())
                zip.closeEntry()

                scans.forEach { scan ->
                    val file = File(scan.imagePath)
                    if (file.exists()) {
                        zip.putNextEntry(ZipEntry("images/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    suspend fun import(source: Uri) {
        val imagesDir = File(context.filesDir, "scans").apply { mkdirs() }
        val importTag = System.currentTimeMillis()
        val restoredPaths = mutableMapOf<String, String>()
        var manifestBytes: ByteArray? = null

        val input = context.contentResolver.openInputStream(source)
            ?: error("Cannot open backup file for reading")
        input.use { stream ->
            ZipInputStream(stream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == "manifest.json" -> manifestBytes = zip.readBytes()
                        entry.name.startsWith("images/") -> {
                            val originalName = entry.name.removePrefix("images/")
                            val outFile = File(imagesDir, "restored_${importTag}_$originalName")
                            outFile.outputStream().use { out -> zip.copyTo(out) }
                            restoredPaths[originalName] = outFile.absolutePath
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }

        val manifest = manifestBytes?.let { Json.decodeFromString<BackupManifest>(it.toString(Charsets.UTF_8)) }
            ?: error("Backup file is missing manifest.json")

        // The whole clear+insert runs in one transaction: if any row fails
        // mid-restore (constraint violation, disk full), it rolls all the way
        // back instead of leaving the user with their history already wiped
        // and only partially restored.
        database.withTransaction {
            scanDao.clearAll()
            favoriteDao.clearAll()
            instructionLinkDao.clearAll()

            scanDao.insertAll(
                manifest.scans.map { scan ->
                    ScanEntity(
                        timestamp = scan.timestamp,
                        category = scan.category,
                        imagePath = scan.imageFileName?.let { restoredPaths[it] } ?: "",
                        topResultId = scan.topResultId,
                        topResultName = scan.topResultName,
                        topResultScore = scan.topResultScore,
                        resultsJson = scan.resultsJson,
                        colorsJson = scan.colorsJson,
                        boundingBoxScore = scan.boundingBoxScore,
                        listingId = scan.listingId
                    )
                }
            )
            favoriteDao.insertAll(
                manifest.favorites.map {
                    FavoriteEntity(it.key, it.itemId, it.name, it.imgUrl, it.category, it.type, it.url, it.addedAt)
                }
            )
            instructionLinkDao.insertAll(
                manifest.instructionLinks.map {
                    InstructionLinkEntity(it.setId, it.url, it.sourceName, it.title, it.savedAt)
                }
            )
        }

        // The collection and settings live in DataStore, not Room — they can't
        // join the transaction above, so restore them right after it commits.
        manifest.collection?.let { collectionRepository.replace(it) }
        manifest.settings?.let { settingsRepository.applySnapshot(it) }
    }
}
