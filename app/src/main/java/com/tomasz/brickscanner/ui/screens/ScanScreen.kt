package com.tomasz.brickscanner.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaActionSound
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import compose.icons.TablerIcons
import compose.icons.tablericons.Barcode
import compose.icons.tablericons.Bolt
import compose.icons.tablericons.BoltOff
import compose.icons.tablericons.Book
import compose.icons.tablericons.Camera
import compose.icons.tablericons.Photo
import compose.icons.tablericons.Qrcode
import compose.icons.tablericons.Search
import compose.icons.tablericons.X
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.net.Uri
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.ui.buySourcesForQuery
import com.tomasz.brickscanner.ui.camera.CameraPreview
import com.tomasz.brickscanner.ui.camera.CameraSession
import com.tomasz.brickscanner.ui.camera.captureImage
import com.tomasz.brickscanner.ui.camera.copyUriToScanFile
import com.tomasz.brickscanner.ui.components.MinifigResultCard
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.MinifigScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay

private enum class NumberSearchMode { SET, PART }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    settingsViewModel: SettingsViewModel,
    cameraSession: CameraSession,
    minifigScanViewModel: MinifigScanViewModel,
    favoritesViewModel: FavoritesViewModel,
    onReview: () -> Unit,
    onScanMinifigBox: () -> Unit,
    onScanBoxBarcode: () -> Unit,
    onScanInstructionsQr: () -> Unit,
    onSetSearch: (setNumber: String) -> Unit = {},
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val shutterSoundEnabled by settingsViewModel.shutterSound.collectAsState()
    val shutterVibrationEnabled by settingsViewModel.shutterVibration.collectAsState()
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

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    val hapticFeedback = LocalHapticFeedback.current
    val shutterSound = remember { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }
    DisposableEffect(Unit) {
        onDispose { shutterSound.release() }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.reset()
            viewModel.pendingImageFile = copyUriToScanFile(context, uri)
            onReview()
        }
    }

    var showSetSearchDialog by remember { mutableStateOf(false) }
    var setSearchInput by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(NumberSearchMode.SET) }
    var partSearchNumber by remember { mutableStateOf<String?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var detectedSetNumber by remember { mutableStateOf<String?>(null) }
    // The raw barcode is kept alongside its resolved item — addToCollection()
    // caches/keys by the raw code, not the item id.
    var detectedMinifig by remember { mutableStateOf<Pair<String, CandidateItem>?>(null) }
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()
    val addedMinifigSlugs by minifigScanViewModel.addedSlugs.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                session = cameraSession,
                onImageCaptureReady = { imageCapture = it },
                onCameraReady = { camera = it },
                onSetNumberDetected = { number -> detectedSetNumber = number },
                onMinifigBarcodeDetected = { code ->
                    minifigScanViewModel.resolveSingle(code) { item ->
                        if (item != null) detectedMinifig = code to item
                    }
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(R.string.scan_camera_permission_message))
                Spacer(Modifier.height(8.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(stringResource(R.string.scan_grant_permission))
                }
            }
        }

        // Top scrim: fades from a dark status-bar backdrop down to transparent,
        // with the category selector sitting right below the status bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.65f),
                        1f to Color.Transparent
                    )
                )
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp)
            ) {
                ScanCategory.entries.forEachIndexed { index, cat ->
                    SegmentedButton(
                        modifier = Modifier.weight(1f),
                        selected = viewModel.category == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        shape = SegmentedButtonDefaults.itemShape(index, ScanCategory.entries.size)
                    ) {
                        Text(
                            cat.label(),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom scrim: fades from transparent to dark behind the capture controls.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.65f)
                    )
                )
                .padding(vertical = 20.dp, horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                Icon(
                    TablerIcons.Photo,
                    contentDescription = stringResource(R.string.scan_pick_from_gallery),
                    tint = Color.White
                )
            }

            FilledIconButton(
                modifier = Modifier.size(72.dp),
                onClick = {
                    val capture = imageCapture ?: return@FilledIconButton
                    if (shutterVibrationEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (shutterSoundEnabled) shutterSound.play(MediaActionSound.SHUTTER_CLICK)
                    captureImage(
                        context = context,
                        imageCapture = capture,
                        onImageSaved = { file ->
                            captureError = null
                            viewModel.reset()
                            viewModel.pendingImageFile = file
                            onReview()
                        },
                        onError = {
                            captureError = context.getString(R.string.scan_capture_error)
                        }
                    )
                }
            ) {
                Icon(
                    TablerIcons.Camera,
                    contentDescription = stringResource(R.string.scan_take_photo),
                    modifier = Modifier.size(36.dp)
                )
            }

            if (camera?.cameraInfo?.hasFlashUnit() == true) {
                IconButton(onClick = {
                    torchOn = !torchOn
                    camera?.cameraControl?.enableTorch(torchOn)
                }) {
                    Icon(
                        if (torchOn) TablerIcons.Bolt else TablerIcons.BoltOff,
                        contentDescription = stringResource(R.string.scan_toggle_flash),
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        // A sealed blind-bag minifigure's own Data Matrix/QR code is also
        // read automatically by the camera above (same always-on treatment
        // as the set-number OCR), but this icon still jumps to the
        // dedicated multi-box scanner for sweeping a whole shelf of boxes at
        // once — the default camera only ever shows one result at a time.
        // A boxed set's own retail barcode, and the instruction booklet's
        // own QR code, keep their own dedicated mode too (reading those
        // continuously by default would be far more prone to misfires than
        // a minifig's error-corrected code).
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 104.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledIconButton(onClick = onScanMinifigBox) {
                Icon(
                    TablerIcons.Qrcode,
                    contentDescription = stringResource(R.string.scan_minifig_barcode)
                )
            }
            FilledIconButton(onClick = onScanBoxBarcode) {
                Icon(
                    TablerIcons.Barcode,
                    contentDescription = stringResource(R.string.scan_box_barcode)
                )
            }
            FilledIconButton(onClick = onScanInstructionsQr) {
                Icon(
                    TablerIcons.Book,
                    contentDescription = stringResource(R.string.scan_instructions_qr)
                )
            }
        }

        // Search by set OR part number — set opens a BrickLink catalog page
        // in the WebView; part shows a quick buy-source picker (there's no
        // public catalog of which parts belong to which set to browse
        // instead, so a lost piece's own number is the fastest way in).
        FilledIconButton(
            onClick = { showSetSearchDialog = true },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 104.dp, start = 12.dp)
        ) {
            Icon(
                TablerIcons.Search,
                contentDescription = stringResource(R.string.scan_set_search)
            )
        }

        if (showSetSearchDialog) {
            AlertDialog(
                onDismissRequest = { showSetSearchDialog = false },
                title = {
                    Text(
                        stringResource(
                            if (searchMode == NumberSearchMode.SET) R.string.scan_set_search_dialog_title
                            else R.string.scan_part_search_dialog_title
                        )
                    )
                },
                text = {
                    Column {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            NumberSearchMode.entries.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = searchMode == mode,
                                    onClick = { searchMode = mode },
                                    shape = SegmentedButtonDefaults.itemShape(index, NumberSearchMode.entries.size)
                                ) {
                                    Text(
                                        stringResource(
                                            if (mode == NumberSearchMode.SET) R.string.scan_search_mode_set
                                            else R.string.scan_search_mode_part
                                        )
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            value = setSearchInput,
                            onValueChange = { setSearchInput = it },
                            placeholder = {
                                Text(
                                    stringResource(
                                        if (searchMode == NumberSearchMode.SET) R.string.scan_set_search_dialog_hint
                                        else R.string.scan_part_search_dialog_hint
                                    )
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val number = setSearchInput.trim()
                            if (number.isNotBlank()) {
                                showSetSearchDialog = false
                                setSearchInput = ""
                                if (searchMode == NumberSearchMode.SET) onSetSearch(number) else partSearchNumber = number
                            }
                        }
                    ) { Text(stringResource(R.string.scan_set_search_dialog_confirm)) }
                },
                dismissButton = {
                    TextButton(onClick = { showSetSearchDialog = false }) {
                        Text(stringResource(R.string.dialog_cancel))
                    }
                }
            )
        }

        partSearchNumber?.let { partNumber ->
            PartSearchResultCard(
                partNumber = partNumber,
                buySourceOrder = buySourceOrder,
                onOpenLink = onOpenLink,
                onDismiss = { partSearchNumber = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }

        // A catalog/instructions book prints a set's number right under its
        // photo — the live camera watches for it the same way it watches
        // for a barcode, no separate mode to switch into. One bad read
        // can't jump here by itself (SetNumberDetector already needs
        // several agreeing frames); this is just "are you sure" before
        // leaving the camera.
        if (partSearchNumber == null) detectedSetNumber?.let { number ->
            LaunchedEffect(number) {
                delay(6000)
                detectedSetNumber = null
            }
            SetNumberDetectedCard(
                setNumber = number,
                onOpen = {
                    detectedSetNumber = null
                    onSetSearch(number)
                },
                onDismiss = { detectedSetNumber = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }

        // Same always-on treatment for a minifig blind-bag's own Data
        // Matrix/QR code — reuses the exact result card the dedicated
        // multi-box scanner shows, so this is just that screen's single-code
        // case folded into the default camera instead of a separate mode.
        if (partSearchNumber == null && detectedSetNumber == null) detectedMinifig?.let { (code, item) ->
            LaunchedEffect(code) {
                delay(6000)
                detectedMinifig = null
            }
            MinifigResultCard(
                item = item,
                isFavorite = favoriteKeys.contains(favoriteKey(item)),
                onToggleFavorite = { favoritesViewModel.toggleFavorite(item) },
                collected = item.id in addedMinifigSlugs,
                onAddToCollection = { minifigScanViewModel.addToCollection(code) },
                onDismiss = { detectedMinifig = null },
                onOpenLink = onOpenLink,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }

        captureError?.let { message ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 112.dp, start = 24.dp, end = 24.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    message,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

// A single missing part's own number is the fastest way to find it again —
// there's no public "which parts does set X contain" catalog to browse
// instead, so this skips straight to a buy search on the raw part number
// (same approach as the box-barcode scan, verified live: marketplaces match
// a bare number far better than one prefixed with "LEGO").
@Composable
private fun PartSearchResultCard(
    partNumber: String,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buyTitle = stringResource(R.string.webview_buy_title, partNumber)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(R.string.part_search_result_title, partNumber),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    val bricklinkUrl = "https://www.bricklink.com/v2/catalog/catalogitem.page?P=${Uri.encode(partNumber)}"
                    onOpenLink("BrickLink – $partNumber", bricklinkUrl, null)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.part_search_open_bricklink))
            }
            Spacer(Modifier.height(6.dp))
            buySourcesForQuery(partNumber, buySourceOrder).forEach { (sourceName, sourceUrl) ->
                OutlinedButton(
                    onClick = { onOpenLink(buyTitle, sourceUrl, null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(sourceName)
                }
                Spacer(Modifier.height(6.dp))
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.part_search_close))
            }
        }
    }
}

// Shown when the live camera reads a set number off a catalog/instructions
// book page (see SetNumberDetector) — a quick "is this right?" instead of
// silently jumping away from the camera on an OCR guess.
@Composable
private fun SetNumberDetectedCard(
    setNumber: String,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.scan_detected_set_title, setNumber),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpen) {
                Text(stringResource(R.string.scan_detected_set_open))
            }
            IconButton(onClick = onDismiss) {
                Icon(TablerIcons.X, contentDescription = stringResource(R.string.dialog_cancel))
            }
        }
    }
}
