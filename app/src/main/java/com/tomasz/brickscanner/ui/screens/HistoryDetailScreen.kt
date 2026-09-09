package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.network.CandidateColor
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.components.AutoDismissMessage
import com.tomasz.brickscanner.ui.components.BoundingBoxImage
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.components.CandidateItemRow
import com.tomasz.brickscanner.ui.components.ColorPredictionRow
import com.tomasz.brickscanner.ui.components.PhotoCropper
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.shareCatalogItemAsImage
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.HistoryViewModel
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

@Composable
fun HistoryDetailScreen(
    scanId: Long,
    viewModel: HistoryViewModel,
    favoritesViewModel: FavoritesViewModel,
    scanViewModel: ScanViewModel,
    settingsViewModel: SettingsViewModel,
    collectionViewModel: CollectionViewModel,
    instructionLinks: Map<String, InstructionLinkEntity> = emptyMap(),
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onRescan: () -> Unit
) {
    val history by viewModel.history.collectAsState()
    val scan = history.find { it.id == scanId }
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()
    val hideFeedback by settingsViewModel.hideFeedback.collectAsState()
    val hideColors by settingsViewModel.hideColors.collectAsState()
    val collectionParts by collectionViewModel.parts.collectAsState()
    val partsIds = remember(collectionParts) { collectionParts.map { it.id }.toSet() }
    val minifigIds by collectionViewModel.minifigIds.collectAsState()
    var feedbackGiven by remember(scanId) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var colorFeedbackGiven by remember(scanId) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    val feedbackSentLabel = stringResource(R.string.results_feedback_sent)
    val feedbackFailedLabel = stringResource(R.string.results_feedback_failed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    if (scan == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.history_not_found))
        }
        return
    }

    var isCropping by rememberSaveable { mutableStateOf(false) }
    if (isCropping) {
        PhotoCropper(
            imageFile = File(scan.imagePath),
            onConfirm = { cropped ->
                isCropping = false
                rescan(scanViewModel, scan.category, cropped, onRescan)
            },
            onCancel = { isCropping = false }
        )
        return
    }

    val items = remember(scan.resultsJson) {
        runCatching { Json.decodeFromString<List<CandidateItem>>(scan.resultsJson) }.getOrDefault(emptyList())
    }
    val colors = remember(scan.colorsJson) {
        runCatching { Json.decodeFromString<List<CandidateColor>>(scan.colorsJson) }.getOrDefault(emptyList())
    }

    val listingId = scan.listingId

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp)
        ) {
            item {
                // Searched-set entries have no local photo — the remote image
                // URL is only a thumbnail, so there's nothing to crop/rescan.
                if (scan.imagePath.isNotBlank() && !scan.imagePath.startsWith("http")) {
                    Box {
                        // Only the bounding box's confidence score is persisted to
                        // history, not its coordinates, so no overlay rectangle here.
                        BoundingBoxImage(imagePath = scan.imagePath, boundingBox = null)
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(onClick = {
                                    rescan(scanViewModel, scan.category, File(scan.imagePath), onRescan)
                                }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.history_rescan))
                                }
                                FilledTonalIconButton(onClick = { isCropping = true }) {
                                    Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.review_crop))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                if (colors.isNotEmpty() && !hideColors) {
                    ColorPredictionRow(
                        colors = colors,
                        onFeedback = if (hideFeedback) null else listingId?.let { id ->
                            { color, isCorrect ->
                                val rank = colors.indexOf(color)
                                viewModel.sendColorFeedback(id, color.id, isCorrect, rank) { success ->
                                    if (success) colorFeedbackGiven = colorFeedbackGiven + (color.id to isCorrect)
                                    feedbackMessage = if (success) feedbackSentLabel else feedbackFailedLabel
                                }
                            }
                        },
                        feedbackGiven = colorFeedbackGiven
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            items(items) { item ->
                val savedLink = if (item.type == "set") instructionLinks[item.id] else null
                // Same "collect a set/figurine from a normal scan" affordance
                // as the scan results screen.
                val canCollect = item.type == "set" || item.type == "fig"
                val seriesLabel = if (canCollect) itemTypeToCategory(item.type)?.label() ?: "" else ""
                // Collected items from a history scan fall back to the scan's
                // own photo when the match carries no image of its own.
                val collectionImageUrl = item.img_url.ifBlank { scan?.imagePath.orEmpty() }
                CandidateItemRow(
                    item = item,
                    onOpenLink = onOpenLink,
                    onFeedback = if (hideFeedback) null else listingId?.let { id ->
                        { isCorrect ->
                            val rank = items.indexOf(item)
                            viewModel.sendFeedback(id, item.id, item.type ?: "part", isCorrect, rank) { success ->
                                if (success) feedbackGiven = feedbackGiven + (item.id to isCorrect)
                                feedbackMessage = if (success) feedbackSentLabel else feedbackFailedLabel
                            }
                        }
                    },
                    feedbackGiven = feedbackGiven[item.id],
                    isFavorite = favoriteKeys.contains(favoriteKey(item)),
                    onToggleFavorite = { favoritesViewModel.toggleFavorite(item) },
                    savedInstructionSource = savedLink?.sourceName,
                    onOpenSavedInstructions = savedLink?.let { link ->
                        { onOpenLink(link.title, link.url, item.id) }
                    },
                    instructionSourceOrder = instructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    onToggleCollected = if (canCollect) {
                        {
                            collectionViewModel.toggleCollectedItem(
                                id = item.id,
                                name = item.name,
                                imgUrl = collectionImageUrl,
                                series = seriesLabel,
                                type = item.type,
                                url = item.external_sites.firstOrNull()?.url
                            )
                        }
                    } else {
                        {
                            if (item.id in partsIds) collectionViewModel.removePart(item.id)
                            else collectionViewModel.addPart(item.id, item.name, collectionImageUrl)
                        }
                    },
                    collected = if (canCollect) item.id in minifigIds else item.id in partsIds,
                    onShareAsImage = {
                        scope.launch {
                            shareCatalogItemAsImage(
                                context,
                                if (collectionImageUrl.startsWith("http")) collectionImageUrl else File(collectionImageUrl),
                                item.name,
                                "ID: ${item.id}"
                            )
                        }
                    }
                )
                HorizontalDivider()
            }
        }

        AutoDismissMessage(message = feedbackMessage) { feedbackMessage = null }
    }
}

private fun rescan(scanViewModel: ScanViewModel, categoryName: String, file: File, onRescan: () -> Unit) {
    runCatching { ScanCategory.valueOf(categoryName) }.getOrNull()?.let { scanViewModel.selectCategory(it) }
    scanViewModel.submitImage(file)
    onRescan()
}
