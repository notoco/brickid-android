package com.tomasz.brickscanner.ui.camera

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.view.PreviewView
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private const val TAG = "BarcodeCameraPreview"

@ExperimentalGetImage
private fun analyzeImage(
    scanner: BarcodeScanner,
    imageProxy: ImageProxy,
    onCodeDetected: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        try {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.let(onCodeDetected)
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

// The analyzer lambda runs scoped under a different opt-in context, so it has
// to be wired up inside an annotated function for the lint check to pass.
@ExperimentalGetImage
private fun startAnalysis(
    analysis: ImageAnalysis,
    executor: java.util.concurrent.Executor,
    scanner: BarcodeScanner,
    onCodeDetected: (String) -> Unit
) {
    analysis.setAnalyzer(executor) { imageProxy ->
        analyzeImage(scanner, imageProxy, onCodeDetected)
    }
}

/**
 * Live camera feed that decodes Data Matrix / QR codes as they appear —
 * used for the blind-bag minifigure box code, not the normal
 * photo-then-upload flow the rest of the app uses.
 */
@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeCameraPreview(
    modifier: Modifier = Modifier,
    onCodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_QR_CODE)
                .build()
        )
    }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    // ML Kit's process() runs on a dedicated background thread — on the main
    // executor every analyzed frame would block the UI thread.
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }

    AndroidView(factory = { previewView }, modifier = modifier)

    DisposableEffect(Unit) {
        onDispose {
            scanner.close()
            analyzerExecutor.shutdown()
            cameraProvider?.unbindAll()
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
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            startAnalysis(analysis, analyzerExecutor, scanner, onCodeDetected)

            provider.unbindAll()
            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start barcode camera", e)
        }
    }
}