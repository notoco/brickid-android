package com.tomasz.brickscanner.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        // Without this, fields left at their default value (e.g. FeedbackRequest.source)
        // are silently dropped from the outgoing JSON — the brickognize API requires
        // "source" and rejects the request with a 422 when it's missing.
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        // NOTE: kept at BASIC (no request/response bodies) — bump to BODY only
        // for local debugging, never ship with it since bodies can contain
        // photo bytes / listing IDs.
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: BrickognizeApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.brickognize.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(BrickognizeApi::class.java)
    }
}
