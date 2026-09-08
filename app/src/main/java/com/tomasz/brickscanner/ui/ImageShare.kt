package com.tomasz.brickscanner.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shares a recognized figure (or any catalog item) as a ready-made card image
 * — figure photo + name + series drawn on a white card, handed to the system
 * share sheet. Falls back to sharing the raw photo-less card if the figure
 * image can't be downloaded (e.g. offline); the text is always on the card.
 */
suspend fun shareCatalogItemAsImage(
    context: Context,
    imageUrl: String?,
    name: String,
    detail: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val directory = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(directory, "catalog_card.jpg")
        file.delete()
        file.outputStream().use { out ->
            val card = composeCard(loadBitmap(context, imageUrl), name, detail, minOf(1200, 1080))
            card.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }.isSuccess
}

suspend fun loadBitmap(context: Context, url: String?): Bitmap? {
    if (url.isNullOrBlank()) return null
    return runCatching {
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .build()
        val drawable = context.imageLoader.execute(request).drawable
        (drawable as? BitmapDrawable)?.bitmap
    }.getOrNull()
}

// Lays out a share card on a fresh Bitmap — keeps every draw call text
// measurable (TextPaint) instead of guessing at wrap points.
private fun composeCard(image: Bitmap?, name: String, detail: String, width: Int): Bitmap {
    val pad = (width * 0.05f).toInt()
    val imageSize = width - pad * 2
    val card = Bitmap.createBitmap(width, width, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(card)
    canvas.drawColor(Color.WHITE)

    val rect = RectF(pad.toFloat(), pad.toFloat(), (pad + imageSize).toFloat(), (pad + imageSize).toFloat())
    if (image != null) {
        canvas.drawBitmap(image, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
    } else {
        canvas.drawRoundRect(rect, 24f, 24f, Paint().apply { color = 0xFFE0E0E0.toInt() })
    }

    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = width * 0.045f
        typeface = Typeface.DEFAULT_BOLD
    }
    val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF666666.toInt()
        textSize = width * 0.032f
        typeface = Typeface.DEFAULT
    }

    // Name centred under the image, wrapped to two lines max.
    val textTop = (pad + imageSize) + pad * 0.4f
    val lines = wrapText(name, namePaint, width - pad * 2).take(2)
    lines.forEachIndexed { i, line ->
        val x = (width - namePaint.measureText(line)) / 2f
        canvas.drawText(line, x, textTop + namePaint.textSize * (i + 1), namePaint)
    }
    if (detail.isNotBlank()) {
        val detailTop = textTop + namePaint.textSize * (lines.size + 1)
        canvas.drawText(detail, (width - detailPaint.measureText(detail)) / 2f, detailTop, detailPaint)
    }
    return card
}

private fun wrapText(text: String, paint: Paint, maxWidth: Int): List<String> {
    if (paint.measureText(text) <= maxWidth) return listOf(text)
    val words = text.split(" ")
    val lines = mutableListOf<String>()
    var current = words.first()
    words.drop(1).forEach { word ->
        val candidate = "$current $word"
        if (paint.measureText(candidate) <= maxWidth) current = candidate
        else {
            lines += current
            current = word
        }
    }
    lines += current
    return lines.ifEmpty { listOf(text) }
}