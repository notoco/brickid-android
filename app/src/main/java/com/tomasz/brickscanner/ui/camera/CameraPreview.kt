package com.tomasz.brickscanner.ui.camera

import android.content.Context
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private const val TAG = "CameraPreview"

// Survives ScanScreen's dispose/remount across bottom-tab switches (Scan ->
// History/Collection/Favorites -> Scan used to fully tear down and reopen
// the camera device every single time, which is what made switching tabs
// feel laggy). The caller (AppRoot) hoists one instance for the app's
// lifetime and calls unbind() explicitly when navigating to a genuinely
// different flow (Review, Results, Settings…) so the camera doesn't stay
// open — and its privacy indicator lit — indefinitely.
class CameraSession {
    internal var provider: ProcessCameraProvider? = null
    internal var preview: Preview? = null
    internal var imageCapture: ImageCapture? = null
    internal var camera: Camera? = null
    internal var bound: Boolean = false

    fun unbind() {
        if (!bound) return
        provider?.let { p ->
            preview?.let { p.unbind(it) }
            imageCapture?.let { p.unbind(it) }
        }
        bound = false
    }
}

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    session: CameraSession,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onCameraReady: (Camera) -> Unit = {}
) {
    val context = LocalContext.current
    // Bind to the Activity lifecycle, not this destination's NavBackStackEntry
    // (see CameraLifecycle.kt) so navigation never tears our camera binding
    // down underneath a screen that just took over.
    val lifecycleOwner = rememberCameraLifecycleOwner()
    val previewView = remember { PreviewView(context) }
    var camera by remember { mutableStateOf(session.camera) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusKey by remember { mutableIntStateOf(0) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera) {
                    val activeCamera = camera ?: return@pointerInput
                    detectTapGestures { offset ->
                        val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(
                            point,
                            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                        )
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        activeCamera.cameraControl.startFocusAndMetering(action)
                        focusPoint = offset
                        focusKey++
                    }
                }
        )

        focusPoint?.let { point ->
            FocusIndicator(point = point, key = focusKey)
        }
    }

    LaunchedEffect(Unit) {
        val existingPreview = session.preview
        val existingCapture = session.imageCapture
        val existingCamera = session.camera
        if (session.bound && existingPreview != null && existingCapture != null && existingCamera != null) {
            // Already bound from a previous mount — just re-point the live
            // Preview use case at this new PreviewView's surface. Skips
            // bindToLifecycle, which is what actually reopens the camera
            // device and was the source of the lag.
            existingPreview.setSurfaceProvider(previewView.surfaceProvider)
            camera = existingCamera
            onImageCaptureReady(existingCapture)
            onCameraReady(existingCamera)
            return@LaunchedEffect
        }
        try {
            val provider = context.getCameraProvider()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            provider.unbindAll()
            val boundCamera = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture
            )
            session.provider = provider
            session.preview = preview
            session.imageCapture = imageCapture
            session.camera = boundCamera
            session.bound = true
            camera = boundCamera
            onImageCaptureReady(imageCapture)
            onCameraReady(boundCamera)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start camera", e)
        }
    }

    // No dispose-time unbind anymore — the binding intentionally survives a
    // bottom-tab switch away from Scan. AppRoot calls session.unbind() when
    // navigating to a non-top-level destination instead (see CameraSession).
}

@Composable
private fun FocusIndicator(point: Offset, key: Int) {
    val density = LocalDensity.current
    val diameterPx = with(density) { 72.dp.toPx() }
    val alpha = remember(key) { Animatable(1f) }
    val scale = remember(key) { Animatable(1.4f) }

    LaunchedEffect(key) {
        scale.animateTo(1f, animationSpec = tween(200))
        delay(400)
        alpha.animateTo(0f, animationSpec = tween(300))
    }

    Box(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer {
                translationX = point.x - diameterPx / 2
                translationY = point.y - diameterPx / 2
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
            }
            .border(2.dp, Color.White, CircleShape)
    )
}

internal suspend fun Context.getCameraProvider(): ProcessCameraProvider = suspendCoroutine { continuation ->
    val future = ProcessCameraProvider.getInstance(this)
    future.addListener(
        {
            try {
                continuation.resume(future.get())
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        },
        ContextCompat.getMainExecutor(this)
    )
}
