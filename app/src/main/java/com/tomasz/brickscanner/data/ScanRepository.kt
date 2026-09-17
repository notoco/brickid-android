package com.tomasz.brickscanner.data

import com.tomasz.brickscanner.network.BrickognizeApi
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.network.ColorFeedbackRequest
import com.tomasz.brickscanner.network.ExternalSite
import com.tomasz.brickscanner.network.FeedbackRequest
import com.tomasz.brickscanner.network.PredictResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

class ScanRepository(
    private val dao: ScanDao,
    private val favoriteDao: FavoriteDao,
    private val instructionLinkDao: InstructionLinkDao,
    private val api: BrickognizeApi
) {
    fun observeHistory(): Flow<List<ScanEntity>> = dao.observeAll()

    /**
     * [broaden] widens the search when the default top_k/min_similarity cut
     * off too aggressively — used for the "show more results" action on a
     * weak/empty match instead of always querying the API at max breadth.
     */
    suspend fun predict(category: ScanCategory, imageFile: File, broaden: Boolean = false): PredictResponse {
        val requestBody = imageFile.asRequestBody("image/jpeg".toMediaType())
        val part = MultipartBody.Part.createFormData("query_image", imageFile.name, requestBody)
        val topK = if (broaden) 50 else 20
        val minSimilarity = if (broaden) 0.0 else 0.3
        return when (category) {
            ScanCategory.AUTO -> api.predictAuto(part, topKItems = topK, minSimilarityItems = minSimilarity)
            ScanCategory.PARTS -> api.predictParts(part, topKItems = topK, minSimilarityItems = minSimilarity)
            ScanCategory.SETS -> api.predictSets(part, topKItems = topK, minSimilarityItems = minSimilarity)
            ScanCategory.FIGS -> api.predictFigs(part, topKItems = topK, minSimilarityItems = minSimilarity)
        }
    }

    suspend fun saveScan(category: ScanCategory, imagePath: String, response: PredictResponse): Long {
        val top = response.items.firstOrNull()
        val entity = ScanEntity(
            timestamp = System.currentTimeMillis(),
            category = category.name,
            imagePath = imagePath,
            topResultId = top?.id,
            topResultName = top?.name,
            topResultScore = top?.score,
            resultsJson = Json.encodeToString(response.items),
            colorsJson = Json.encodeToString(response.colors),
            boundingBoxScore = response.bounding_box?.score,
            listingId = response.listing_id
        )
        return dao.insert(entity)
    }

    suspend fun deleteScan(scan: ScanEntity) = dao.delete(scan)

    /**
     * Records a manual "search by set number" lookup as a photo-less history
     * entry — same category as a scanned set, one candidate item pointing at
     * the BrickLink page the search opened.
     */
    suspend fun recordSetSearch(setNumber: String, bricklinkUrl: String): Long {
        val item = CandidateItem(
            id = setNumber,
            name = setNumber,
            img_url = "",
            external_sites = listOf(ExternalSite("BrickLink", bricklinkUrl)),
            type = "set",
            score = 0.0
        )
        return dao.insert(
            ScanEntity(
                timestamp = System.currentTimeMillis(),
                category = ScanCategory.SETS.name,
                imagePath = "",
                topResultId = setNumber,
                topResultName = setNumber,
                topResultScore = null,
                resultsJson = Json.encodeToString(listOf(item)),
                colorsJson = "[]",
                listingId = null
            )
        )
    }

    // Re-inserts as a new row (fresh id) — used for "undo delete", not a
    // general restore/import path.
    suspend fun restoreScan(scan: ScanEntity) = dao.insert(scan.copy(id = 0))

    suspend fun deleteScans(ids: Set<Long>) = dao.deleteByIds(ids)

    suspend fun clearHistory() = dao.clearAll()

    suspend fun getAllImagePaths(): List<String> = dao.getAllImagePaths()

    suspend fun sendFeedback(
        listingId: String,
        itemId: String,
        itemType: String,
        isCorrect: Boolean,
        itemRank: Int
    ) {
        api.saveFeedback(
            FeedbackRequest(
                listing_id = listingId,
                item_id = itemId,
                item_type = itemType,
                is_prediction_correct = isCorrect,
                item_rank = itemRank
            )
        )
    }

    suspend fun sendColorFeedback(
        listingId: String,
        colorId: String,
        isCorrect: Boolean,
        colorRank: Int
    ) {
        api.saveColorFeedback(
            ColorFeedbackRequest(
                listing_id = listingId,
                is_prediction_correct = isCorrect,
                color_id = colorId,
                color_rank = colorRank
            )
        )
    }

    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoriteDao.observeAll()

    suspend fun addFavorite(item: CandidateItem) {
        favoriteDao.insert(
            FavoriteEntity(
                key = favoriteKey(item),
                itemId = item.id,
                name = item.name,
                imgUrl = item.img_url,
                category = item.category,
                type = item.type,
                url = item.external_sites.firstOrNull()?.url,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeFavorite(item: CandidateItem) = favoriteDao.deleteByKey(favoriteKey(item))

    suspend fun removeFavorite(favorite: FavoriteEntity) = favoriteDao.delete(favorite)

    suspend fun addSetFavorite(setNumber: String, name: String, url: String, imgUrl: String = "") {
        favoriteDao.insert(
            FavoriteEntity(
                key = "set:$setNumber",
                itemId = setNumber,
                name = name.ifBlank { setNumber },
                imgUrl = imgUrl,
                category = null,
                type = "set",
                url = url,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeSetFavorite(setNumber: String) = favoriteDao.deleteByKey("set:$setNumber")

    /**
     * Fills in the searched-set history entry once its BrickLink page loaded
     * and we can read the set image + page title off it.
     */
    suspend fun stampSetSearch(setNumber: String, imageUrl: String?, name: String?) {
        dao.stampSetSearch(setNumber, imageUrl?.takeIf { it.isNotBlank() }, name?.takeIf { it.isNotBlank() })
    }

    fun observeInstructionLinks(): Flow<List<InstructionLinkEntity>> = instructionLinkDao.observeAll()

    suspend fun saveInstructionLink(
        setId: String,
        url: String,
        sourceName: String,
        title: String,
        localPdfPath: String? = null
    ) {
        instructionLinkDao.insert(
            InstructionLinkEntity(
                setId = setId,
                url = url,
                sourceName = sourceName,
                title = title,
                savedAt = System.currentTimeMillis(),
                localPdfPath = localPdfPath
            )
        )
    }

    // Record a PDF download against whatever's already saved for this set (or
    // start a fresh entry if nothing was saved yet) without clobbering its
    // url/sourceName/title.
    suspend fun attachInstructionPdf(setId: String, sourceUrl: String, sourceName: String, title: String, localPdfPath: String) {
        val existing = instructionLinkDao.getAll().firstOrNull { it.setId == setId }
        instructionLinkDao.insert(
            (existing ?: InstructionLinkEntity(setId, sourceUrl, sourceName, title, System.currentTimeMillis()))
                .copy(localPdfPath = localPdfPath)
        )
    }

    suspend fun removeInstructionLink(setId: String) {
        instructionLinkDao.getAll().firstOrNull { it.setId == setId }?.localPdfPath?.let { path ->
            runCatching { File(path).delete() }
        }
        instructionLinkDao.deleteForSet(setId)
    }
}

fun favoriteKey(item: CandidateItem): String = "${item.type ?: "part"}:${item.id}"
