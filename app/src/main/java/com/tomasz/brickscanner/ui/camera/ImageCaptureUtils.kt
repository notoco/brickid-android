package com.tomasz.brickscanner.ui.camera

import android.content.Context
import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.core.content.ContextCompat
import java.io.File

private fun scansDir(context: Context): File =
    File(context.filesDir, "scans").apply { mkdirs() }

fun captureImage(
    context: Context,
    imageCapture: ImageCapture,
    onImageSaved: (File) -> Unit,
    onError: (Exception) -> Unit
) {
    val photoFile = File(scansDir(context), "scan_${System.currentTimeMillis()}.jpg")
    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                onImageSaved(photoFile)
            }

            override fun onError(exception: ImageCaptureException) {
                onError(exception)
            }
        }
    )
}

fun copyUriToScanFile(context: Context, uri: Uri): File {
    val file = File(scansDir(context), "scan_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}

/**
 * Deletes captured scan photos plus orphaned crop artifacts. Called when the
 * whole history is cleared (that action has no undo, so destroying the image
 * files is fine) — single-row deletes intentionally keep the file so
 * "undo delete" can still show the restored photo.
 */
fun deleteScanFiles(scanImagePaths: List<String>) {
    scanImagePaths.forEach { runCatching { File(it).delete() } }
}

/** Removes crop_*.jpg leftovers from cancelled/discarded crop sessions. */
fun deleteCropFiles(context: Context) {
    scansDir(context).listFiles()
        ?.filter { it.name.startsWith("crop_") }
        ?.forEach { runCatching { it.delete() } }
}
