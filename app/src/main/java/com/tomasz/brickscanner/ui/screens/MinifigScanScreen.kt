package com.tomasz.brickscanner.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.camera.BarcodeCameraPreview
import com.tomasz.brickscanner.ui.shareCatalogItemAsImage
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.MinifigDetection
import com.tomasz.brickscanner.ui.viewmodel.MinifigScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.sqrt

// Chips scale with the code's own on-screen size multiplied by the user's
// chosen factor, and never grow above 1/5 of the camera view — nor into a
// neighbouring code's space, however many codes are on screen.
private const val MIN_CHIP_DP = 40f
private const val MAX_CHIP_FRACTION = 0.2f

private data class CodeAnchor(val code: String, val x: Float, val y: Float)

@Composable
fun MinifigScanScreen(
    viewModel: MinifigScanViewModel,
    settingsViewModel: SettingsViewModel,
    favoritesViewModel: FavoritesViewModel,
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

    val state by viewModel.state.collectAsState()
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()
    val thumbSize by settingsViewModel.minifigThumbSize.collectAsState()
    val shutterSoundEnabled by settingsViewModel.shutterSound.collectAsState()
    val shutterVibrationEnabled by settingsViewModel.shutterVibration.collectAsState()

    var torchOn by remember { mutableStateOf(false) }
    var torchAvailable by remember { mutableStateOf(false) }
    val hapticFeedback = LocalHapticFeedback.current
    val shutterSound = remember { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }
    DisposableEffect(Unit) {
        onDispose { shutterSound.release() }
    }
    // One short sound + vibration whenever a new figure resolves on screen.
    LaunchedEffect(Unit) {
        viewModel.matchEvents.collect {
            if (shutterSoundEnabled) shutterSound.play(MediaActionSound.SHUTTER_CLICK)
            if (shutterVibrationEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            BarcodeCameraPreview(
                modifier = Modifier.fillMaxSize(),
                torchEnabled = torchOn,
                onTorchAvailable = { torchAvailable = it },
                onCodesDetected = viewModel::onCodesDetected
            )
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(16.dp),
                color = Color.Black.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    stringResource(R.string.minifig_scan_hint),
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

            // Anchor a result chip over every code the camera currently sees —
            // sweep across a stack of boxes to reveal them all at once. The
            // chip is sized from the code itself × the user's chosen factor
            // and can reach up to 1/5 of the camera view, but never grows
            // into a neighbouring code's space.
            val contentWidth = maxWidth.value
            val contentHeight = maxHeight.value
            if (state.detections.isNotEmpty()) {
                val frame = state.detections.first()
                val scale = max(contentWidth / frame.frameW, contentHeight / frame.frameH)
                val screenW = frame.frameW * scale
                val screenH = frame.frameH * scale
                val offX = (contentWidth - screenW) / 2f
                val offY = (contentHeight - screenH) / 2f
                val selectedCode = state.selectedCode
                // Centres of every resolved code on screen, in dp — the
                // normalized coords live in the same 4:3 frame as the preview.
                val anchors = state.detections.mapNotNull { d ->
                    if (d.item == null && !d.notInCatalog) null
                    else CodeAnchor(d.code, d.x * screenW + offX, d.y * screenH + offY)
                }
                val maxChip = contentHeight * MAX_CHIP_FRACTION
                anchors.forEach { anchor ->
                    val detection = state.detections.find { it.code == anchor.code } ?: return@forEach
                    val codeSize = max(detection.boxW * screenW, detection.boxH * screenH)
                    val nearest = anchors.minOfOrNull { other ->
                        if (other.code == anchor.code) Float.MAX_VALUE
                        else sqrt(
                            (other.x - anchor.x) * (other.x - anchor.x) +
                                (other.y - anchor.y) * (other.y - anchor.y)
                        )
                    } ?: Float.MAX_VALUE
                    val chipSize = (codeSize * thumbSize.multiplier)
                        .coerceIn(MIN_CHIP_DP, minOf(maxChip, nearest * 0.9f))
                    MinifigDetectionChip(
                        detection = detection,
                        imageWidth = chipSize,
                        selected = detection.code == selectedCode,
                        onClick = { viewModel.select(detection.code) },
                        modifier = Modifier.offset(
                            x = (anchor.x - chipSize / 2).dp,
                            y = (anchor.y - chipSize / 2).dp
                        )
                    )
                }
            }

            val selected = state.detections.firstOrNull { it.code == state.selectedCode }
            if (selected?.item != null) {
                MinifigResultCard(
                    item = selected.item,
                    isFavorite = favoriteKeys.contains(favoriteKey(selected.item)),
                    onToggleFavorite = { favoritesViewModel.toggleFavorite(selected.item) },
                    onDismiss = viewModel::clearSelection,
                    onOpenLink = onOpenLink,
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
private fun MinifigDetectionChip(
    detection: MinifigDetection,
    imageWidth: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (detection.notInCatalog) {
        // Unknown code — just a small marker so the user knows it was read.
        Surface(
            modifier = modifier.size(40.dp),
            shape = RoundedCornerShape(20),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 4.dp,
            onClick = onClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    val item = detection.item ?: return
    // Image centred exactly on the code, sized to the code itself so it stays
    // on its own box; the name sits in a pill right underneath.
    val border = if (selected) MaterialTheme.colorScheme.primary else Color.White
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(imageWidth.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, border),
            shadowElevation = 4.dp,
            onClick = onClick
        ) {
            Box(contentAlignment = Alignment.Center) {
                AsyncImage(
                    model = item.img_url,
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Surface(
            modifier = Modifier.width(imageWidth.dp),
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Text(
                item.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun MinifigResultCard(
    item: CandidateItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val primarySite = item.external_sites.firstOrNull()
    val scope = rememberCoroutineScope()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = item.img_url,
                    contentDescription = item.name,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val idAndCategory = listOfNotNull(
                        stringResource(R.string.results_item_id, item.id),
                        item.category
                    ).joinToString(" · ")
                    Text(
                        idAndCategory,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(item.id))
                            Toast.makeText(context, idCopiedLabel, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedIconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = stringResource(R.string.results_favorite),
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedIconButton(onClick = {
                    // Share the figure as a ready-made card image (photo +
                    // name + series); text-only fallback if that fails.
                    scope.launch {
                        val detail = listOfNotNull("ID: ${item.id}", item.category).joinToString(" · ")
                        val shared = shareCatalogItemAsImage(context, item.img_url, item.name, detail)
                        if (!shared) {
                            val shareText = buildString {
                                append(item.name)
                                append(" (ID: ${item.id})")
                                primarySite?.let { site ->
                                    append("\n")
                                    append(site.url)
                                }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, null))
                        }
                    }
                }) {
                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.results_share))
                }
                Spacer(Modifier.weight(1f))
                if (primarySite != null) {
                    Button(onClick = { onOpenLink(item.name, primarySite.url, null) }) {
                        Text(stringResource(R.string.minifig_scan_open_bricklink))
                    }
                }
            }
        }
    }
}