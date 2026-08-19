package com.tomasz.brickscanner.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Downscales and re-compresses a captured/picked photo in place before it's
 * uploaded, so recognition requests stay fast even on full-resolution camera shots.
 */
fun compressImageFile(file: File, maxDimension: Int = 1280, quality: Int = 85) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    val longestSide = max(bounds.outWidth, bounds.outHeight)
    if (longestSide <= 0 || longestSide <= maxDimension) return

    var inSampleSize = 1
    while (longestSide / (inSampleSize * 2) >= maxDimension) {
        inSampleSize *= 2
    }

    val sampled = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
    ) ?: return

    val scale = maxDimension.toFloat() / max(sampled.width, sampled.height)
    val scaled = if (scale < 1f) {
        val targetWidth = (sampled.width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (sampled.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(sampled, targetWidth, targetHeight, true)
    } else {
        sampled
    }

    FileOutputStream(file).use { out ->
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
    }

    if (scaled !== sampled) sampled.recycle()
    scaled.recycle()
}
