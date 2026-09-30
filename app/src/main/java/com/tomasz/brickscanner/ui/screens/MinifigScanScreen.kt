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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.max
import kotlin.math.roundToInt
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
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.MinifigDetection
import com.tomasz.brickscanner.ui.viewmodel.MinifigScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel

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

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            BarcodeCameraPreview(
                modifier = Modifier.fillMaxSize(),
                torchEnabled = torchOn,
                onTorchAvailable = { torchAvailable = it },
                onCodesDetected = viewModel::onCodesDetected
            )
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 16.dp, end = 76.dp),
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

            // Pinned to the right edge (so nothing jumps sideways), but each
            // chip rides at the height of its own box's code — sorted top to
            // bottom and pushed apart where two would collide.
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val viewW = with(density) { maxWidth.toPx() }
                val viewH = with(density) { maxHeight.toPx() }
                val slotPx = with(density) { maxOf(40f, BASE_THUMBNAIL_DP * thumbSize.multiplier + 12f).dp.toPx() }
                val gapPx = with(density) { 8.dp.toPx() }
                val minTop = with(density) { 116.dp.toPx() }
                var prevBottomStart = minTop - gapPx
                var prevBottomEnd = minTop - gapPx
                // Chips sit on the side opposite their code; the 40-60% band
                // keeps whatever side they were on so they don't flip-flop.
                val sides = remember { HashMap<String, Boolean>() }
                state.detections.sortedBy { it.y }.forEach { detection ->
                    // Preview fills the view (FILL_CENTER): the camera frame is
                    // scaled to cover it, cropping whichever axis overflows.
                    val scale = max(viewW / detection.frameW, viewH / detection.frameH)
                    val offsetY = (viewH - detection.frameH * scale) / 2f
                    val centerY = offsetY + detection.y * detection.frameH * scale
                    val offsetX = (viewW - detection.frameW * scale) / 2f
                    val codeX = (offsetX + detection.x * detection.frameW * scale) / viewW
                    val onLeft = when {
                        codeX > 0.6f -> true
                        codeX < 0.4f -> false
                        else -> sides[detection.code] ?: false
                    }
                    sides[detection.code] = onLeft
                    val prevBottom = if (onLeft) prevBottomStart else prevBottomEnd
                    val top = max(centerY - slotPx / 2f, prevBottom + gapPx).coerceAtMost(viewH - slotPx)
                    if (onLeft) prevBottomStart = top + slotPx else prevBottomEnd = top + slotPx
                    Box(
                        modifier = Modifier
                            .align(if (onLeft) Alignment.TopStart else Alignment.TopEnd)
                            .offset { IntOffset(0, top.roundToInt()) }
                            .padding(start = if (onLeft) 12.dp else 0.dp, end = if (onLeft) 0.dp else 12.dp)
                            .widthIn(max = 220.dp)
                            .alpha(if (detection.stale) 0.45f else 1f)
                    ) {
                        MinifigDetectionChip(
                            detection = detection,
                            thumbnailDp = BASE_THUMBNAIL_DP * thumbSize.multiplier,
                            selected = detection.code == state.selectedCode,
                            onClick = { viewModel.select(detection.code) }
                        )
                    }
                }
            }

            val selected = state.detections.firstOrNull { it.code == state.selectedCode }
            if (selected?.item != null) {
                val addedSlugs by viewModel.addedSlugs.collectAsState()
                MinifigResultCard(
                    item = selected.item,
                    isFavorite = favoriteKeys.contains(favoriteKey(selected.item)),
                    onToggleFavorite = { favoritesViewModel.toggleFavorite(selected.item) },
                    collected = selected.item.id in addedSlugs,
                    onAddToCollection = { viewModel.addToCollection(selected.code) },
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

// Base thumbnail size in the fixed top-right stack, before the user's
// Settings > minifig thumbnail size multiplier is applied.
private const val BASE_THUMBNAIL_DP = 32f

@Composable
private fun MinifigDetectionChip(
    detection: MinifigDetection,
    thumbnailDp: Float,
    selected: Boolean,
    onClick: () -> Unit
) {
    if (detection.notInCatalog) {
        // Unknown code — just a small marker so the user knows it was read.
        Surface(
            shape = RoundedCornerShape(20),
            color = Color.Black.copy(alpha = 0.7f),
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 4.dp,
            onClick = onClick
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Text("?", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }
        return
    }
    val item = detection.item ?: return
    val border = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.7f),
        border = BorderStroke(2.dp, border),
        shadowElevation = 4.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.img_url,
                contentDescription = item.name,
                modifier = Modifier.size(thumbnailDp.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(8.dp))
            Text(
                item.name,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp)
            )
        }
    }
}

@Composable
private fun MinifigResultCard(
    item: CandidateItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    collected: Boolean,
    onAddToCollection: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val addedLabel = stringResource(R.string.minifig_scan_added_to_collection, item.name)
    val primarySite = item.external_sites.firstOrNull()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    // Tapping the photo — not an automatic add on recognition
                    // — is the one thing that puts a scanned figure into the
                    // collection, so sweeping a shelf of boxes doesn't dump
                    // every single one in before the user decides what they
                    // actually want.
                    AsyncImage(
                        model = item.img_url,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onAddToCollection()
                                Toast.makeText(context, addedLabel, Toast.LENGTH_SHORT).show()
                            },
                        contentScale = ContentScale.Fit
                    )
                    if (collected) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).size(22.dp),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = stringResource(R.string.minifig_scan_in_collection),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(3.dp)
                            )
                        }
                    }
                }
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