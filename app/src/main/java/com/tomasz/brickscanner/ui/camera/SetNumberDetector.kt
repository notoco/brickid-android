package com.tomasz.brickscanner.ui.camera

import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

private const val TAG = "SetNumberDetector"

// A catalog/instructions book prints a set's number right under its photo —
// short, isolated, digits-only (optionally "-1" for a sub-model) — unlike a
// sentence or a copyright year buried in running text. Matches "852",
// "577-1" but not "LEGO 1978" or a page number inside a longer line.
private val SET_NUMBER_PATTERN = Regex("""\d{2,6}(-\d{1,3})?""")

private fun looksLikeSetNumber(text: String): Boolean =
    SET_NUMBER_PATTERN.matches(text.trim())

/**
 * Pulls set-number-shaped text blocks out of one recognized frame, closest
 * to the bottom of the frame first — that's where a catalog page prints the
 * number, right under the photo.
 */
private fun extractCandidates(result: Text): List<String> =
    result.textBlocks
        .mapNotNull { block ->
            val value = block.text.trim()
            val box = block.boundingBox
            if (box != null && looksLikeSetNumber(value)) value to box.bottom else null
        }
        .sortedByDescending { it.second }
        .map { it.first }

// Both detectors share the one frame/ImageAnalysis use case (CameraX only
// takes a single analyzer per use case) — the imageProxy is only closed once
// both have finished with it.
@ExperimentalGetImage
private fun analyzeFrame(
    recognizer: TextRecognizer,
    barcodeScanner: BarcodeScanner,
    imageProxy: ImageProxy,
    onCandidates: (List<String>) -> Unit,
    onBarcodesDetected: (List<String>) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }
    try {
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val textTask = recognizer.process(image)
            .addOnSuccessListener { result -> onCandidates(extractCandidates(result)) }
            .addOnFailureListener { e -> Log.e(TAG, "Text recognition failed", e) }
        val barcodeTask = barcodeScanner.process(image)
            .addOnSuccessListener { barcodes ->
                val values = barcodes.mapNotNull { it.rawValue?.takeIf(String::isNotBlank) }
                if (values.isNotEmpty()) onBarcodesDetected(values)
            }
            .addOnFailureListener { e -> Log.e(TAG, "Barcode scan failed", e) }
        Tasks.whenAll(textTask, barcodeTask).addOnCompleteListener { imageProxy.close() }
    } catch (e: Exception) {
        Log.e(TAG, "Frame analysis failed", e)
        imageProxy.close()
    }
}

@ExperimentalGetImage
internal fun startSetNumberAnalysis(
    analysis: androidx.camera.core.ImageAnalysis,
    executor: java.util.concurrent.Executor,
    recognizer: TextRecognizer,
    barcodeScanner: BarcodeScanner,
    onCandidates: (List<String>) -> Unit,
    onBarcodesDetected: (List<String>) -> Unit
) {
    analysis.setAnalyzer(executor) { imageProxy ->
        analyzeFrame(recognizer, barcodeScanner, imageProxy, onCandidates, onBarcodesDetected)
    }
}

internal fun newSetNumberRecognizer(context: android.content.Context): TextRecognizer {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    // Delivered through Play Services on demand, same as barcode scanning —
    // kick off (or confirm) the install as soon as the camera opens.
    runCatching {
        ModuleInstall.getClient(context)
            .installModules(ModuleInstallRequest.newBuilder().addApi(recognizer).build())
    }
    return recognizer
}

// Same Data Matrix / QR formats as the dedicated multi-box minifig scanner
// (BarcodeCameraPreview) — blind-bag box codes.
internal fun newMinifigBarcodeScanner(context: android.content.Context): BarcodeScanner {
    val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_QR_CODE)
            .build()
    )
    runCatching {
        ModuleInstall.getClient(context)
            .installModules(ModuleInstallRequest.newBuilder().addApi(scanner).build())
    }
    return scanner
}

/**
 * Watches a stream of per-frame candidate readings (closest-to-bottom
 * first) and reports a set number only once it's been read the same way
 * across several consecutive frames — a single misread digit shouldn't
 * jump the camera to the wrong set. Won't repeat the same number twice in a
 * row; it re-arms once the page is turned (the number disappears for a
 * while, or a different one shows up).
 */
class SetNumberDetector(
    private val framesRequired: Int = 3,
    private val historySize: Int = 5,
    private val emptyFramesToReset: Int = 10
) {
    private val recentReadings = ArrayDeque<String>()
    private var lastReported: String? = null
    private var emptyStreak = 0

    fun onFrame(candidates: List<String>): String? {
        val best = candidates.firstOrNull()
        if (best == null) {
            emptyStreak++
            if (emptyStreak >= emptyFramesToReset) {
                recentReadings.clear()
                lastReported = null
            }
            return null
        }
        emptyStreak = 0
        recentReadings.addLast(best)
        while (recentReadings.size > historySize) recentReadings.removeFirst()

        val (number, count) = recentReadings
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value } ?: return null
        if (count >= framesRequired && number != lastReported) {
            lastReported = number
            return number
        }
        return null
    }
}

/**
 * Same "don't repeat, re-arm once it's gone" debounce as [SetNumberDetector],
 * but without the majority vote — a decoded Data Matrix/QR code is already
 * error-corrected, so a single read is as trustworthy as five of them.
 */
class BarcodeDetector(private val emptyFramesToReset: Int = 10) {
    private var lastReported: String? = null
    private var emptyStreak = 0

    fun onFrame(codes: List<String>): String? {
        val best = codes.firstOrNull()
        if (best == null) {
            emptyStreak++
            if (emptyStreak >= emptyFramesToReset) lastReported = null
            return null
        }
        emptyStreak = 0
        if (best == lastReported) return null
        lastReported = best
        return best
    }
}
