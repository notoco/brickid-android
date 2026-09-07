package com.tomasz.brickscanner.network

import androidx.compose.runtime.Stable
import kotlinx.serialization.Serializable

// @Stable so Compose can skip recomposing result lists when a candidate's
// data hasn't actually changed (e.g. just a feedback toggle on one row).
@Stable
@Serializable
data class PredictResponse(
    val listing_id: String,
    val bounding_box: BoundingBox? = null,
    val items: List<CandidateItem> = emptyList(),
    val colors: List<CandidateColor> = emptyList()
)

@Stable
@Serializable
data class BoundingBox(
    val left: Double,
    val upper: Double,
    val right: Double,
    val lower: Double,
    val image_width: Double,
    val image_height: Double,
    val score: Double
)

@Stable
@Serializable
data class CandidateItem(
    val id: String,
    val name: String,
    val img_url: String,
    val external_sites: List<ExternalSite> = emptyList(),
    val category: String? = null,
    val type: String? = null,
    val score: Double
)

@Stable
@Serializable
data class ExternalSite(
    val name: String,
    val url: String
)

@Stable
@Serializable
data class CandidateColor(
    val id: String,
    val name: String,
    val score: Double
)

@Serializable
data class FeedbackRequest(
    val listing_id: String,
    val item_id: String,
    val item_type: String,
    val is_prediction_correct: Boolean,
    val source: String = "external-app",
    val item_rank: Int
)

@Serializable
data class ColorFeedbackRequest(
    val listing_id: String,
    val is_prediction_correct: Boolean,
    val source: String = "external-app",
    val color_id: String,
    val color_rank: Int
)

// The API's OpenAPI schema claims an empty `{}` response, but it actually
// returns this — decoding straight to Unit fails on the unexpected field.
@Serializable
data class FeedbackResponse(
    val feedback_id: String? = null
)
