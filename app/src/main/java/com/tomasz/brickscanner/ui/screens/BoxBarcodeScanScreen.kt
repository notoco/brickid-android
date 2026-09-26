package com.tomasz.brickscanner.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.common.Barcode
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.ui.buySourcesForQuery
import com.tomasz.brickscanner.ui.camera.BarcodeCameraPreview
import androidx.compose.ui.platform.LocalContext

// LEGO set boxes carry a normal retail EAN-13 (some regions/older sets use
// UPC-A) barcode — unlike the printed set number, it isn't a useful lookup
// key on its own (there's no public EAN->set-number catalog), but every
// marketplace's own search matches it just fine against the raw digits, so
// this screen skips catalog resolution entirely and goes straight to a buy
// search (verified live on Allegro/eBay/Ceneo).
@Composable
fun BoxBarcodeScanScreen(
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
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
    // Locked onto the first code seen — a box's barcode doesn't change while
    // it's in frame, so there's nothing to gain from re-detecting it every
    // frame like the multi-figure minifig scanner does.
    var scannedCode by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            BarcodeCameraPreview(
                modifier = Modifier.fillMaxSize(),
                formats = listOf(Barcode.FORMAT_EAN_13, Barcode.FORMAT_UPC_A),
                torchEnabled = torchOn,
                onTorchAvailable = { torchAvailable = it },
                onCodesDetected = { detections ->
                    if (scannedCode == null) {
                        detections.firstOrNull()?.rawValue?.let { scannedCode = it }
                    }
                }
            )
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 16.dp, end = 76.dp),
                color = Color.Black.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    stringResource(R.string.box_barcode_scan_hint),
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

            scannedCode?.let { code ->
                BoxBarcodeResultCard(
                    code = code,
                    buySourceOrder = buySourceOrder,
                    onOpenLink = onOpenLink,
                    onScanAgain = { scannedCode = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                )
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

@Composable
private fun BoxBarcodeResultCard(
    code: String,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onScanAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buyTitle = stringResource(R.string.webview_buy_title, code)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.box_barcode_scan_detected, code),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))
            buySourcesForQuery(code, buySourceOrder).forEach { (sourceName, sourceUrl) ->
                OutlinedButton(
                    onClick = { onOpenLink(buyTitle, sourceUrl, null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(sourceName)
                }
                Spacer(Modifier.height(6.dp))
            }
            TextButton(onClick = onScanAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.box_barcode_scan_again))
            }
        }
    }
}
