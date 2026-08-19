package com.tomasz.brickscanner.network

import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

/**
 * Client for the public brickognize.com recognition API (api.brickognize.com).
 * Reverse-engineered from its published OpenAPI schema — unofficial, may change.
 */
interface BrickognizeApi {

    @Multipart
    @POST("predict/parts/")
    suspend fun predictParts(
        @Part queryImage: MultipartBody.Part,
        @Query("top_k_items") topKItems: Int = 20,
        @Query("min_similarity_items") minSimilarityItems: Double = 0.3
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
}
