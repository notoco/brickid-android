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
import androidx.compose.runtime.DisposableEffect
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

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onImageCaptureReady: (ImageCapture) -> Unit,
    onCameraReady: (Camera) -> Unit = {}
) {
    val context = LocalContext.current
    // Bind to the Activity lifecycle, not this destination's NavBackStackEntry
    // (see CameraLifecycle.kt) so navigation never tears our camera binding
    // down underneath a screen that just took over.
    val lifecycleOwner = rememberCameraLifecycleOwner()
    val previewView = remember { PreviewView(context) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusKey by remember { mutableIntStateOf(0) }
    // Held so the camera can be released on dispose — it's bound to the
    // Activity lifecycle, not the composable's, so without this explicit
    // unbind it would keep running (streaming frames, holding the flashlight
    // open) while Review/Results are on screen.
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    // The specific use cases we bound — on dispose we release exactly these,
    // never a global unbindAll() which could kill the other camera screen's
    // freshly bound preview during a navigation transition.
    var previewUseCase by remember { mutableStateOf<Preview?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }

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
        try {
            val provider = context.getCameraProvider()
            cameraProvider = provider
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            provider.unbindAll()
            previewUseCase = preview
            imageCaptureUseCase = imageCapture
            camera = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture
            )
            onImageCaptureReady(imageCapture)
            camera?.let(onCameraReady)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start camera", e)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Release only the cases we bound, so a navigation transition
            // overlapping two camera screens can't unbind the other screen's
            // preview (a global unbindAll() here would freeze that camera).
            cameraProvider?.let { provider ->
                previewUseCase?.let { provider.unbind(it) }
                imageCaptureUseCase?.let { provider.unbind(it) }
            }
        }
    }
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
