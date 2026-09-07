package com.tomasz.brickscanner.ui.components

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.util.decodeSampledBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "PhotoCropper"

// Resize-handle identifiers: the 4 corners + 4 edge midpoints.
private const val HANDLE_TL = 0
private const val HANDLE_T = 1
private const val HANDLE_TR = 2
private const val HANDLE_R = 3
private const val HANDLE_BR = 4
private const val HANDLE_B = 5
private const val HANDLE_BL = 6
private const val HANDLE_L = 7

// Hit target for resize handles (bigger than the visual square).
private const val HANDLE_HIT_PX = 48f
// Inset so the interior "move" box doesn't steal edge/corner drags.
private const val MOVE_INSET_PX = 27f
private const val MIN_CROP_PX = 48f
// Unset marker — the crop rect is initialized from the fitted image on first
// successful layout, so it always default to the whole (base) image.
private const val UNSET = -1f

/**
 * Classic in-app crop: the photo is shown fitted, a selection rectangle on
 * top can be dragged to move and grown/shrunk with 8 handles, and pinch-zooming
 * the photo underneath (or panning it by dragging outside the selection) is
 * still available. Whatever sits inside the selection is the final crop.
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

    var cropL by rememberSaveable { mutableStateOf(UNSET) }
    var cropT by rememberSaveable { mutableStateOf(UNSET) }
    var cropR by rememberSaveable { mutableStateOf(UNSET) }
    var cropB by rememberSaveable { mutableStateOf(UNSET) }

    val density = LocalDensity.current

    // On first real layout, default the selection to the whole fitted image.
    LaunchedEffect(containerSize) {
        if (cropL == UNSET && containerSize != IntSize.Zero) {
            with(density) {
                val fit = fittedRect(currentBitmap.width, currentBitmap.height, containerSize.width, containerSize.height)
                cropL = fit.left
                cropT = fit.top
                cropR = fit.right
                cropB = fit.bottom
            }
        }
    }

    fun clampMove(dx: Float, dy: Float, fit: Rect) {
        val width = cropR - cropL
        val height = cropB - cropT
        cropL = (cropL + dx).coerceIn(fit.left, fit.right - width)
        cropT = (cropT + dy).coerceIn(fit.top, fit.bottom - height)
        cropR = cropL + width
        cropB = cropT + height
    }

    fun resize(handle: Int, dx: Float, dy: Float, fit: Rect) {
        when (handle) {
            HANDLE_TL -> {
                cropL = (cropL + dx).coerceIn(fit.left, cropR - MIN_CROP_PX)
                cropT = (cropT + dy).coerceIn(fit.top, cropB - MIN_CROP_PX)
            }
            HANDLE_T -> cropT = (cropT + dy).coerceIn(fit.top, cropB - MIN_CROP_PX)
            HANDLE_TR -> {
                cropR = (cropR + dx).coerceIn(cropL + MIN_CROP_PX, fit.right)
                cropT = (cropT + dy).coerceIn(fit.top, cropB - MIN_CROP_PX)
            }
            HANDLE_R -> cropR = (cropR + dx).coerceIn(cropL + MIN_CROP_PX, fit.right)
            HANDLE_BR -> {
                cropR = (cropR + dx).coerceIn(cropL + MIN_CROP_PX, fit.right)
                cropB = (cropB + dy).coerceIn(cropT + MIN_CROP_PX, fit.bottom)
            }
            HANDLE_B -> cropB = (cropB + dy).coerceIn(cropT + MIN_CROP_PX, fit.bottom)
            HANDLE_BL -> {
                cropL = (cropL + dx).coerceIn(fit.left, cropR - MIN_CROP_PX)
                cropB = (cropB + dy).coerceIn(cropT + MIN_CROP_PX, fit.bottom)
            }
            HANDLE_L -> cropL = (cropL + dx).coerceIn(fit.left, cropR - MIN_CROP_PX)
        }
    }

    val fitRect = remember(containerSize) {
        fittedRect(currentBitmap.width, currentBitmap.height, containerSize.width, containerSize.height)
    }
    val ready = cropL != UNSET && containerSize != IntSize.Zero

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
                .clipToBounds()
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    // Two-finger pinch to zoom the photo; single finger dragged
                    // OUTSIDE the selection pans it. Child interaction targets
                    // consume their own drags, which cancels this detector.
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

            if (ready) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    // Scrim around the selection, kept clear inside it.
                    drawRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, 0f), size = size.copy(height = cropT))
                    drawRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, cropB), size = size.copy(width = size.width, height = size.height - cropB))
                    drawRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, cropT), size = size.copy(width = cropL, height = cropB - cropT))
                    drawRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(cropR, cropT), size = size.copy(width = size.width - cropR, height = cropB - cropT))

                    val borderWidth = 4f
                    drawRect(Color.White, topLeft = Offset(cropL, cropT), size = androidx.compose.ui.geometry.Size(cropR - cropL, cropB - cropT), style = Stroke(width = borderWidth))

                    // Visual handle squares at corners + edge midpoints.
                    fun handleSquare(center: Offset, half: Float = 7f) {
                        drawRect(
                            Color.White,
                            topLeft = Offset(center.x - half, center.y - half),
                            size = androidx.compose.ui.geometry.Size(half * 2, half * 2)
                        )
                    }
                    val cx = (cropL + cropR) / 2f
                    val cy = (cropT + cropB) / 2f
                    handleSquare(Offset(cropL, cropT))
                    handleSquare(Offset(cx, cropT))
                    handleSquare(Offset(cropR, cropT))
                    handleSquare(Offset(cropR, cy))
                    handleSquare(Offset(cropR, cropB))
                    handleSquare(Offset(cx, cropB))
                    handleSquare(Offset(cropL, cropB))
                    handleSquare(Offset(cropL, cy))
                }

                // Drag anywhere inside the selection (away from its edges)
                // moves the whole selection.
                val interiorW = max(1f, cropR - cropL - MOVE_INSET_PX * 2)
                val interiorH = max(1f, cropB - cropT - MOVE_INSET_PX * 2)
                Box(
                    modifier = Modifier
                        .offset { IntOffset((cropL + MOVE_INSET_PX).roundToInt(), (cropT + MOVE_INSET_PX).roundToInt()) }
                        .size(with(density) { interiorW.toDp() }, with(density) { interiorH.toDp() })
                        .pointerInput(fitRect) {
                            detectDragGestures { change, dragAmount ->
                                clampMove(dragAmount.x, dragAmount.y, fitRect)
                                change.consume()
                            }
                        }
                )

                // 8 resize handles: 4 corners + edge midpoints.
                @Composable
                fun handleBoxAt(handle: Int) {
                    val cx = when (handle) {
                        HANDLE_L, HANDLE_TL, HANDLE_BL -> cropL
                        HANDLE_R, HANDLE_TR, HANDLE_BR -> cropR
                        else -> (cropL + cropR) / 2f
                    }
                    val cy = when (handle) {
                        HANDLE_T, HANDLE_TL, HANDLE_TR -> cropT
                        HANDLE_B, HANDLE_BL, HANDLE_BR -> cropB
                        else -> (cropT + cropB) / 2f
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((cx - HANDLE_HIT_PX / 2).roundToInt(), (cy - HANDLE_HIT_PX / 2).roundToInt()) }
                            .size(with(density) { HANDLE_HIT_PX.toDp() })
                            .pointerInput(fitRect, handle) {
                                detectDragGestures { change, dragAmount ->
                                    resize(handle, dragAmount.x, dragAmount.y, fitRect)
                                    change.consume()
                                }
                            }
                    )
                }
                handleBoxAt(HANDLE_TL)
                handleBoxAt(HANDLE_T)
                handleBoxAt(HANDLE_TR)
                handleBoxAt(HANDLE_R)
                handleBoxAt(HANDLE_BR)
                handleBoxAt(HANDLE_B)
                handleBoxAt(HANDLE_BL)
                handleBoxAt(HANDLE_L)
            }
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
                    if (!ready) return@FilledIconButton
                    val selection = Rect(cropL, cropT, cropR, cropB)
                    val cropped = cropToSelection(currentBitmap, containerSize, userScale, Offset(offsetX, offsetY), selection)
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

// Where ContentScale.Fit paints the bitmap inside the container, in
// container (pixel) coordinates.
private fun fittedRect(bw: Int, bh: Int, cw: Int, ch: Int): Rect {
    if (cw == 0 || ch == 0) return Rect(0f, 0f, 0f, 0f)
    val scale = min(cw.toFloat() / bw, ch.toFloat() / bh)
    val w = bw * scale
    val h = bh * scale
    return Rect((cw - w) / 2f, (ch - h) / 2f, (cw + w) / 2f, (ch + h) / 2f)
}

private fun cropToSelection(
    bitmap: Bitmap,
    containerSize: IntSize,
    userScale: Float,
    offset: Offset,
    selection: Rect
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

    val topLeft = toBitmapSpace(Offset(selection.left, selection.top))
    val bottomRight = toBitmapSpace(Offset(selection.right, selection.bottom))

    val left = topLeft.x.roundToInt().coerceIn(0, bitmap.width - 1)
    val top = topLeft.y.roundToInt().coerceIn(0, bitmap.height - 1)
    val right = bottomRight.x.roundToInt().coerceIn(left + 1, bitmap.width)
    val bottom = bottomRight.y.roundToInt().coerceIn(top + 1, bitmap.height)

    return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
}