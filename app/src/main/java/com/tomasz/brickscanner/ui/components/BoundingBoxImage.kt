package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.network.BoundingBox
import java.io.File
import kotlin.math.max

/**
 * The captured photo with the recognition API's detected bounding box drawn on
 * top, mapped through ContentScale.Crop's center-crop transform.
 */
@Composable
fun BoundingBoxImage(imagePath: String, boundingBox: BoundingBox?, modifier: Modifier = Modifier) {
    var containerSize by remember { mutableStateOf(Size.Zero) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(12.dp))
    ) {
        AsyncImage(
            // Searched sets carry a remote image URL; scanned photos are
            // local files — BoundingBoxImage is only called with the latter,
            // but accept both so it can't crash on a bare URL either.
            model = if (imagePath.startsWith("http")) imagePath else File(imagePath),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .onSizeChanged { containerSize = Size(it.width.toFloat(), it.height.toFloat()) },
            contentScale = ContentScale.Crop
        )

        if (boundingBox != null && containerSize != Size.Zero) {
            Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                val imgW = boundingBox.image_width.toFloat()
                val imgH = boundingBox.image_height.toFloat()
                if (imgW <= 0f || imgH <= 0f) return@Canvas

                val scale = max(containerSize.width / imgW, containerSize.height / imgH)
                val drawnW = imgW * scale
                val drawnH = imgH * scale
                val offsetX = (containerSize.width - drawnW) / 2f
                val offsetY = (containerSize.height - drawnH) / 2f

                val left = offsetX + boundingBox.left.toFloat() * scale
                val top = offsetY + boundingBox.upper.toFloat() * scale
                val right = offsetX + boundingBox.right.toFloat() * scale
                val bottom = offsetY + boundingBox.lower.toFloat() * scale

                drawRect(
                    color = Color(0xFF00E676),
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    style = Stroke(width = 4.dp.toPx())
                )
            }
        }
    }
}
