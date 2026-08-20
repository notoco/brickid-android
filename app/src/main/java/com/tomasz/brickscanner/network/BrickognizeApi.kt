package com.tomasz.brickscanner.network

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

/**
 * Client for the public brickognize.com recognition API (api.brickognize.com).
 * Reverse-engineered from its published OpenAPI schema — unofficial, may change.
 */
interface BrickognizeApi {

    /** General endpoint: matches across parts, sets, figs and stickers at once. */
    @Multipart
    @POST("predict/")
    suspend fun predictAuto(
        @Part queryImage: MultipartBody.Part,
        @Query("predict_color") predictColor: Boolean = true,
        @Query("top_k_items") topKItems: Int = 20,
        @Query("top_k_colors") topKColors: Int = 5,
        @Query("min_similarity_items") minSimilarityItems: Double = 0.3,
        @Query("min_similarity_colors") minSimilarityColors: Double = 0.2
    ): PredictResponse

    @Multipart
    @POST("predict/parts/")
    suspend fun predictParts(
        @Part queryImage: MultipartBody.Part,
        @Query("predict_color") predictColor: Boolean = true,
        @Query("top_k_items") topKItems: Int = 20,
        @Query("top_k_colors") topKColors: Int = 5,
        @Query("min_similarity_items") minSimilarityItems: Double = 0.3,
        @Query("min_similarity_colors") minSimilarityColors: Double = 0.2
    ): PredictResponse

    @Multipart
    @POST("predict/sets/")
    suspend fun predictSets(
        @Part queryImage: MultipartBody.Part,
        @Query("top_k_items") topKItems: Int = 20,
        @Query("min_similarity_items") minSimilarityItems: Double = 0.3
    ): PredictResponse

    @Multipart
    @POST("predict/figs/")
    suspend fun predictFigs(
        @Part queryImage: MultipartBody.Part,
        @Query("top_k_items") topKItems: Int = 20,
        @Query("min_similarity_items") minSimilarityItems: Double = 0.3
    ): PredictResponse

    // The OpenAPI schema claims these return an empty object, but they
    // actually return {"feedback_id": "..."} — decode a real response type,
    // not Unit, or deserialization throws despite the request succeeding.
    @POST("feedback/")
    suspend fun saveFeedback(@Body body: FeedbackRequest): FeedbackResponse

    @POST("feedback/color/")
    suspend fun saveColorFeedback(@Body body: ColorFeedbackRequest): FeedbackResponse
}
