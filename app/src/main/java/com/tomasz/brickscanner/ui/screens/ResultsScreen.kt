package com.tomasz.brickscanner.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.tomasz.brickscanner.data.FavoriteEntity
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.data.buildWantedListXml
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.ui.components.AutoDismissMessage
import com.tomasz.brickscanner.ui.components.BoundingBoxImage
import com.tomasz.brickscanner.ui.components.CandidateItemRow
import com.tomasz.brickscanner.ui.components.ColorPredictionRow
import com.tomasz.brickscanner.ui.components.PhotoCropper
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.shareCatalogItemAsImage
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.ScanUiState
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val LOW_CONFIDENCE_THRESHOLD = 0.5
private const val WEAK_MATCH_THRESHOLD = 0.4

@Composable
fun ResultsScreen(
    viewModel: ScanViewModel,
    favoritesViewModel: FavoritesViewModel,
    settingsViewModel: SettingsViewModel,
    collectionViewModel: CollectionViewModel,
    instructionLinks: Map<String, InstructionLinkEntity> = emptyMap(),
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    hideBrickLinkExport: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState as? ScanUiState.Success
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    val feedbackGiven by viewModel.feedbackGiven.collectAsState()
    val colorFeedbackGiven by viewModel.colorFeedbackGiven.collectAsState()
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()
    val hideFeedback by settingsViewModel.hideFeedback.collectAsState()
    val hideColors by settingsViewModel.hideColors.collectAsState()
    val isBroadening by viewModel.isBroadening.collectAsState()
val collectionParts by collectionViewModel.parts.collectAsState()

    val partsIds = remember(collectionParts) { collectionParts.map { it.id }.toSet() }
    val minifigIds by collectionViewModel.minifigIds.collectAsState()
    if (state == null) {
        // A failed prediction must not strand the user on an indefinite
        // spinner — show an error and let them go back via the top bar.
        if (uiState is ScanUiState.Error) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.error_unknown),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    var isCropping by rememberSaveable { mutableStateOf(false) }
    if (isCropping) {
        PhotoCropper(
            imageFile = File(state.imagePath),
            onConfirm = { cropped ->
                isCropping = false
                viewModel.submitImage(cropped)
            },
            onCancel = { isCropping = false }
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportedLabel = stringResource(R.string.favorites_export_success)
    val exportFailedLabel = stringResource(R.string.favorites_export_failed)

    // Export the current scan's matches straight to a BrickLink Wanted List.
    val resultsExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val items = state.response.items.withIndex().map { (index, item) ->
                    FavoriteEntity(
                        key = "$index:${item.id}",
                        itemId = item.id,
                        name = item.name,
                        imgUrl = item.img_url,
                        category = null,
                        type = item.type ?: "fig",
                        url = item.external_sites.firstOrNull()?.url,
                        addedAt = System.currentTimeMillis()
                    )
                }
                val message = withContext(Dispatchers.IO) {
                    runCatching {
                        val xml = buildWantedListXml(items)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                            ?: error("Cannot open destination")
                    }.fold(onSuccess = { exportedLabel }, onFailure = { exportFailedLabel })
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val feedbackSentLabel = stringResource(R.string.results_feedback_sent)
    val feedbackFailedLabel = stringResource(R.string.results_feedback_failed)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp)
        ) {
            item {
                Box {
                    BoundingBoxImage(
                        imagePath = state.imagePath,
                        boundingBox = state.response.bounding_box
                    )
                    FilledTonalIconButton(
                        onClick = { isCropping = true },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.review_crop))
                    }
                }
                Spacer(Modifier.height(16.dp))

                val bbScore = state.response.bounding_box?.score
                if (bbScore != null && bbScore < LOW_CONFIDENCE_THRESHOLD) {
                    Text(
                        stringResource(R.string.results_low_confidence),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(12.dp))
                }

                if (state.response.colors.isNotEmpty() && !hideColors) {
                    ColorPredictionRow(
                        colors = state.response.colors,
                        onFeedback = if (hideFeedback) null else { color, isCorrect ->
                            viewModel.sendColorFeedback(color, isCorrect) { success ->
                                feedbackMessage = if (success) feedbackSentLabel else feedbackFailedLabel
                            }
                        },
                        feedbackGiven = colorFeedbackGiven
                    )
                    Spacer(Modifier.height(16.dp))
                }

                Text(
                    stringResource(R.string.results_matches, state.category.label()),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                if (state.response.items.isNotEmpty() && !hideBrickLinkExport) {
                    OutlinedButton(
                        onClick = { resultsExportLauncher.launch("brickid-results-wanted-list.xml") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.results_export_bricklink, state.response.items.size))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            val topScore = state.response.items.firstOrNull()?.score
            val showBroaden = state.response.items.isEmpty() ||
                (topScore != null && topScore < WEAK_MATCH_THRESHOLD)

            if (state.response.items.isEmpty()) {
                item {
                    Text(stringResource(R.string.results_empty))
                }
            }

            if (showBroaden) {
                item {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.broadenSearch() },
                        enabled = !isBroadening,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isBroadening) {
                            CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp))
                        } else {
                            Text(stringResource(R.string.results_broaden_search))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            items(state.response.items, key = { it.id }) { item ->
                val savedLink = if (item.type == "set") instructionLinks[item.id] else null
                // Sets and figurines found by a normal scan can go straight
                // onto the collection list — the row labels them with their
                // category ("Zestaw"/"Figurka") instead of a blind-bag series.
                val canCollect = item.type == "set" || item.type == "fig"
                val seriesLabel = if (canCollect) itemTypeToCategory(item.type)?.label() ?: "" else ""
                CandidateItemRow(
                    item = item,
                    onOpenLink = onOpenLink,
                    onFeedback = if (hideFeedback) null else { isCorrect ->
                        viewModel.sendFeedback(item, isCorrect) { success ->
                            feedbackMessage = if (success) feedbackSentLabel else feedbackFailedLabel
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
                                imgUrl = item.img_url,
                                series = seriesLabel,
                                type = item.type,
                                url = item.external_sites.firstOrNull()?.url
                            )
                        }
                    } else {
                        {
                            if (item.id in partsIds) collectionViewModel.removePart(item.id)
                            else collectionViewModel.addPart(item.id, item.name, item.img_url)
                        }
                    },
                    collected = if (canCollect) item.id in minifigIds else item.id in partsIds,
                    onShareAsImage = {
                        scope.launch {
                            shareCatalogItemAsImage(context, item.img_url, item.name, "ID: ${item.id}")
                        }
                    }
                )
                HorizontalDivider()
            }
        }

        AutoDismissMessage(message = feedbackMessage) { feedbackMessage = null }
    }
}
