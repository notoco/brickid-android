package com.tomasz.brickscanner.data

import com.tomasz.brickscanner.network.BrickognizeApi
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
    private val api: BrickognizeApi
) {
    fun observeHistory(): Flow<List<ScanEntity>> = dao.observeAll()

    suspend fun predict(category: ScanCategory, imageFile: File): PredictResponse {
        val requestBody = imageFile.asRequestBody("image/jpeg".toMediaType())
        val part = MultipartBody.Part.createFormData("query_image", imageFile.name, requestBody)
        return when (category) {
            ScanCategory.AUTO -> api.predictAuto(part)
            ScanCategory.PARTS -> api.predictParts(part)
            ScanCategory.SETS -> api.predictSets(part)
            ScanCategory.FIGS -> api.predictFigs(part)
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
            boundingBoxScore = response.bounding_box?.score
        )
        return dao.insert(entity)
    }

    suspend fun deleteScan(scan: ScanEntity) = dao.delete(scan)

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
}
