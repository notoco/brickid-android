package com.tomasz.brickscanner.ui.camera

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private const val TAG = "BarcodeCameraPreview"

/**
 * A single code decoded on the latest camera frame, already mapped into the
 * rotated (portrait) display frame so result chips can be anchored directly
 * over where the code actually is. Coordinates are normalized (0..1) within
 * the rotated frame given by [rotW]/[rotH]; [boxW]/[boxH] are the code's
 * bounding-box size so chips can scale to match it.
 */
data class CodeDetection(
    val rawValue: String,
    val x: Float,
    val y: Float,
    val boxW: Float,
    val boxH: Float,
    val rotW: Int,
    val rotH: Int
)

@ExperimentalGetImage
private fun analyzeFrame(
    scanner: BarcodeScanner,
    imageProxy: ImageProxy,
    onCodesDetected: (List<CodeDetection>) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        try {
            val rotation = imageProxy.imageInfo.rotationDegrees
            val image = InputImage.fromMediaImage(mediaImage, rotation)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val width = imageProxy.width
                    val height = imageProxy.height
                    if (width == 0 || height == 0) return@addOnSuccessListener
                    val (rotW, rotH) = if (rotation % 180 == 0) width to height else height to width
                    val detections = barcodes.mapNotNull { barcode ->
                        val value = barcode.rawValue?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val box = barcode.boundingBox ?: return@mapNotNull null
                        // ML Kit reports the box in the un-rotated sensor
                        // frame; flip it into display (portrait) coordinates.
                        val cx = (box.left + box.right) / 2f / width
                        val cy = (box.top + box.bottom) / 2f / height
                        val (x, y) = rotateToDisplay(cx, cy, rotation)
                        val bw = (box.right - box.left).toFloat() / width
                        val bh = (box.bottom - box.top).toFloat() / height
                        val (boxW, boxH) = if (rotation % 180 == 0) bw to bh else bh to bw
                        CodeDetection(value, x, y, boxW, boxH, rotW, rotH)
                    }
                    if (detections.isNotEmpty()) onCodesDetected(detections)
                }
                .addOnCompleteListener { imageProxy.close() }
        } catch (e: Exception) {
            Log.e(TAG, "Barcode analysis failed", e)
            imageProxy.close()
        }
    } else {
        imageProxy.close()
    }
}

private fun rotateToDisplay(cx: Float, cy: Float, rotationDegrees: Int): Pair<Float, Float> =
    when (rotationDegrees) {
        90 -> Pair(1f - cy, cx)
        180 -> Pair(1f - cx, 1f - cy)
        270 -> Pair(cy, 1f - cx)
        else -> Pair(cx, cy)
    }

// The analyzer lambda runs scoped under a different opt-in context, so it has
// to be wired up inside an annotated function for the lint check to pass.
@ExperimentalGetImage
private fun startAnalysis(
    analysis: ImageAnalysis,
    executor: java.util.concurrent.Executor,
    scanner: BarcodeScanner,
    onCodesDetected: (List<CodeDetection>) -> Unit
) {
    analysis.setAnalyzer(executor) { imageProxy ->
        analyzeFrame(scanner, imageProxy, onCodesDetected)
    }
}

/**
 * Live camera feed that decodes barcodes as they appear and reports ALL of
 * them with their screen positions on every frame — lets the calling screen
 * identify an entire stack of blind-boxes (or a single box's barcode) at
 * once. [formats] defaults to the Data Matrix / QR codes minifig blind-bags
 * use; pass e.g. EAN_13/UPC_A for a set box's printed barcode instead.
 */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeCameraPreview(
    modifier: Modifier = Modifier,
    formats: List<Int> = listOf(Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_QR_CODE),
    torchEnabled: Boolean = false,
    onTorchAvailable: (Boolean) -> Unit = {},
    onCodesDetected: (List<CodeDetection>) -> Unit
) {
    val context = LocalContext.current
    // Bind to the Activity lifecycle (see CameraLifecycle.kt) so leaving this
    // screen can't tear the camera down underneath the scan screen that
    // rebinds on top of it.
    val lifecycleOwner = rememberCameraLifecycleOwner()
    val previewView = remember { PreviewView(context) }
    val scanner = remember(formats) {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(formats.first(), *formats.drop(1).toIntArray())
                .build()
        )
    }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    // The bound Camera — held so the torch toggle can reach cameraControl.
    var camera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    // ML Kit's process() runs on a dedicated background thread — on the main
    // executor every analyzed frame would block the UI thread.
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    // Only the use cases we bound are released on dispose — never a global
    // unbindAll(), which would otherwise kill the other camera screen's
    // freshly bound preview during a navigation transition.
    var previewUseCase by remember { mutableStateOf<Preview?>(null) }
    var analysisUseCase by remember { mutableStateOf<ImageAnalysis?>(null) }

    AndroidView(factory = { previewView }, modifier = modifier)

    // Mirror the torch state onto the camera whenever the caller flips it.
    LaunchedEffect(torchEnabled) {
        camera?.let { c ->
            if (c.cameraInfo.hasFlashUnit()) c.cameraControl.enableTorch(torchEnabled)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            scanner.close()
            analyzerExecutor.shutdown()
            cameraProvider?.let { provider ->
                previewUseCase?.let { provider.unbind(it) }
                analysisUseCase?.let { provider.unbind(it) }
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            // Play Services delivers the barcode-detection model on demand
            // instead of bundling it in the APK — kick off (or confirm) the
            // install as soon as this screen opens, so it's ready well before
            // the user points the camera at an actual code.
            runCatching {
                ModuleInstall.getClient(context)
                    .installModules(ModuleInstallRequest.newBuilder().addApi(scanner).build())
            }

            val provider = context.getCameraProvider()
            cameraProvider = provider
            // Both use cases share the same 4:3 aspect so a code's position
            // in the analysis frame maps 1:1 onto the preview (the chips are
            // anchored using the analysis geometry).
            val resolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build()
            val preview = Preview.Builder()
                .setResolutionSelector(resolutionSelector)
                .build()
                .also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            startAnalysis(analysis, analyzerExecutor, scanner, onCodesDetected)
            previewUseCase = preview
            analysisUseCase = analysis

            provider.unbindAll()
            val boundCamera = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
            camera = boundCamera
            onTorchAvailable(boundCamera.cameraInfo.hasFlashUnit())
            if (torchEnabled) boundCamera.cameraControl.enableTorch(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start barcode camera", e)
        }
    }
}