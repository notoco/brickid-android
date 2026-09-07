package com.tomasz.brickscanner.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.util.decodeSampledBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt
import android.util.Log

private const val TAG = "PhotoCropper"

/**
 * Minimal in-app crop UI: pinch to zoom, drag to pan the photo behind a
 * fixed viewport; whatever is visible in the viewport becomes the crop.
 * No external library, no separate Activity — just Compose, so it's fully
 * themed/localized and has none of the system-bar-overlap issues a
 * pre-Android-15 third-party cropper Activity runs into.
 */
@Composable
fun PhotoCropper(
    imageFile: File,
    onConfirm: (File) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember { mutableStateOf(false) }

    fun recycle() {
        bitmap?.recycle()
        bitmap = null
    }
    DisposableEffect(imageFile) {
        onDispose { recycle() }
    }
    LaunchedEffect(imageFile) {
        // Decoding up to a 2048px bitmap blocks for tens of ms — never on
        // the main/UI thread.
        val decoded = withContext(Dispatchers.Default) {
            try {
                decodeSampledBitmap(imageFile, maxDimension = 2048)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode image", e)
                null
            }
        }
        if (decoded == null) {
            loadFailed = true
        } else {
            bitmap = decoded
        }
    }

    if (loadFailed) {
        LaunchedEffect(Unit) { onCancel() }
        return
    }
    val currentBitmap = bitmap
    if (currentBitmap == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var userScale by rememberSaveable { mutableStateOf(1f) }
    var offsetX by rememberSaveable { mutableStateOf(0f) }
    var offsetY by rememberSaveable { mutableStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        userScale = (userScale * zoom).coerceIn(1f, 6f)
                        offsetX += pan.x
                        offsetY += pan.y
                    }
                }
        ) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = userScale
                        scaleY = userScale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OutlinedIconButton(onClick = onCancel, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.dialog_cancel))
            }
            FilledIconButton(
                onClick = {
                    val cropped = cropToViewport(currentBitmap, containerSize, userScale, Offset(offsetX, offsetY))
                    val destFile = File(imageFile.parentFile, "crop_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(destFile).use { out ->
                        cropped.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    cropped.recycle()
                    recycle()
                    onConfirm(destFile)
                },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = stringResource(R.string.review_use_photo)
                )
            }
        }
    }
}

private fun cropToViewport(
    bitmap: Bitmap,
    containerSize: IntSize,
    userScale: Float,
    offset: Offset
): Bitmap {
    if (containerSize.width == 0 || containerSize.height == 0) return bitmap

    val baseScale = min(
        containerSize.width.toFloat() / bitmap.width,
        containerSize.height.toFloat() / bitmap.height
    )
    val totalScale = baseScale * userScale
    val containerCenter = Offset(containerSize.width / 2f, containerSize.height / 2f)
    val bitmapCenter = Offset(bitmap.width / 2f, bitmap.height / 2f)

    fun toBitmapSpace(container: Offset): Offset =
        bitmapCenter + (container - containerCenter - offset) / totalScale

    val topLeft = toBitmapSpace(Offset.Zero)
    val bottomRight = toBitmapSpace(Offset(containerSize.width.toFloat(), containerSize.height.toFloat()))

    val left = topLeft.x.roundToInt().coerceIn(0, bitmap.width - 1)
    val top = topLeft.y.roundToInt().coerceIn(0, bitmap.height - 1)
    val right = bottomRight.x.roundToInt().coerceIn(left + 1, bitmap.width)
    val bottom = bottomRight.y.roundToInt().coerceIn(top + 1, bitmap.height)

    return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
}