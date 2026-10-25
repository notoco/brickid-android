package com.tomasz.brickscanner.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.common.Barcode
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.ui.camera.BarcodeCameraPreview
import com.tomasz.brickscanner.ui.openInBrowser

// LEGO prints a QR code on the instruction booklet. Scanning it here and
// jumping straight to lego.com's own "I just scanned this" registration step
// (registrationStep=scanned&scanId=<the raw code>) reproduces exactly what
// their website's own camera-scan flow does — skips their camera-prompt
// step entirely since we already decoded it, lands in the user's own logged-
// in browser session (no LEGO Builder app involved), and verified live:
// does NOT trigger the "ask an adult" + math-problem gate that the Builder
// app's own "earn points" flow shows every time.
@Composable
fun InstructionsQrScanScreen() {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    var torchOn by remember { mutableStateOf(false) }
    var torchAvailable by remember { mutableStateOf(false) }
    // Guards against re-opening the browser on every single analyzed frame
    // while the same code is still sitting in view — only a genuinely new
    // code value triggers another open.
    var lastHandledValue by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            BarcodeCameraPreview(
                modifier = Modifier.fillMaxSize(),
                formats = listOf(Barcode.FORMAT_QR_CODE),
                torchEnabled = torchOn,
                onTorchAvailable = { torchAvailable = it },
                onCodesDetected = { detections ->
                    val raw = detections.firstOrNull()?.rawValue
                    if (raw != null && raw != lastHandledValue) {
                        lastHandledValue = raw
                        val scanUrl = "https://www.lego.com/pl-pl/member/collections" +
                            "?registrationStep=scanned&scanId=${Uri.encode(raw)}"
                        openInBrowser(context, scanUrl)
                    }
                }
            )
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 16.dp, end = 76.dp),
                color = Color.Black.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    stringResource(R.string.instructions_qr_scan_hint),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            if (torchAvailable) {
                FilledIconButton(
                    onClick = { torchOn = !torchOn },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 24.dp, end = 12.dp)
                ) {
                    Icon(
                        if (torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = stringResource(R.string.scan_toggle_flash)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.scan_camera_permission_message))
                Spacer(Modifier.height(8.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(stringResource(R.string.scan_grant_permission))
                }
            }
        }
    }
}
