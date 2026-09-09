package com.tomasz.brickscanner.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.FavoriteEntity
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.buildWantedListXml
import com.tomasz.brickscanner.data.bricklinkItemImageUrl
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.ui.components.CategoryBadge
import com.tomasz.brickscanner.ui.components.ItemActionButtons
import com.tomasz.brickscanner.ui.components.ItemListRow
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.shareCatalogItemAsImage
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    collectionViewModel: CollectionViewModel,
    instructionLinks: Map<String, InstructionLinkEntity> = emptyMap(),
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    hideBrickLinkExport: Boolean = false,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<ScanCategory?>(null) }
val collectionParts by collectionViewModel.parts.collectAsState()

    val partsIds = remember(collectionParts) { collectionParts.map { it.id }.toSet() }
    val minifigIds by collectionViewModel.minifigIds.collectAsState()
    if (favorites.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.favorites_empty),
                modifier = Modifier.padding(32.dp)
            )
        }
        return
    }

    val filtered = remember(favorites, query, categoryFilter) {
        favorites.filter { fav ->
            (categoryFilter == null || itemTypeToCategory(fav.type) == categoryFilter) &&
                (query.isBlank() || fav.name.contains(query, ignoreCase = true) || fav.itemId.contains(query, ignoreCase = true))
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportedLabel = stringResource(R.string.favorites_export_success)
    val exportFailedLabel = stringResource(R.string.favorites_export_failed)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val toExport = filtered
                // XML building + file I/O off the main thread — bricklists can
                // be large and this used to freeze the UI for a moment.
                val message = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    runCatching {
                        val xml = buildWantedListXml(toExport)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                            ?: error("Cannot open destination")
                    }.fold(onSuccess = { exportedLabel }, onFailure = { exportFailedLabel })
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(stringResource(R.string.history_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text(stringResource(R.string.history_filter_all)) }
                )
            }
            items(ScanCategory.entries.filter { it != ScanCategory.AUTO }) { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                    label = { Text(cat.label()) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!hideBrickLinkExport) {
            OutlinedButton(
                onClick = { exportLauncher.launch("brickid-wanted-list.xml") },
                enabled = filtered.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                Text(stringResource(R.string.favorites_export_bricklink, filtered.size))
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.history_no_results))
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.key }) { favorite ->
                    val savedLink = if (favorite.type == "set") instructionLinks[favorite.itemId] else null
                    val canCollect = favorite.type == "set" || favorite.type == "fig"
                    val seriesLabel = if (canCollect) itemTypeToCategory(favorite.type)?.label() ?: "" else ""
                    FavoriteRow(
                        favorite = favorite,
                        onClick = {
                            favorite.url?.let {
                                onOpenLink(favorite.name, it, if (favorite.type == "set") favorite.itemId else null)
                            }
                        },
                        onRemove = { viewModel.remove(favorite) },
                        onOpenLink = onOpenLink,
                        savedInstructionSource = savedLink?.sourceName,
                        onOpenSavedInstructions = savedLink?.let { link ->
                            { onOpenLink(link.title, link.url, favorite.itemId) }
                        },
                        instructionSourceOrder = instructionSourceOrder,
                        buySourceOrder = buySourceOrder,
                        onToggleCollected = {
                            if (favorite.type == "set" || favorite.type == "fig") {
                                collectionViewModel.toggleCollectedItem(
                                    id = favorite.itemId,
                                    name = favorite.name,
                                    imgUrl = favorite.imgUrl,
                                    series = seriesLabel,
                                    type = favorite.type,
                                    url = favorite.url
                                )
                            } else if (favorite.itemId in partsIds) {
                                collectionViewModel.removePart(favorite.itemId)
                            } else {
                                collectionViewModel.addPart(favorite.itemId, favorite.name, favorite.imgUrl)
                            }
                        },
                        collected = if (canCollect) favorite.itemId in minifigIds else favorite.itemId in partsIds
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    favorite: FavoriteEntity,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    savedInstructionSource: String? = null,
    onOpenSavedInstructions: (() -> Unit)? = null,
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onToggleCollected: (() -> Unit)? = null,
    collected: Boolean = false
) {
    // Sets searched by number have no photo of their own — fall back to the
    // deterministic BrickLink CDN thumbnail.
    val imgUrl = remember(favorite) {
        favorite.imgUrl.ifBlank { bricklinkItemImageUrl(favorite.type, favorite.itemId) }
    }
    val imageModel = remember(imgUrl) { if (imgUrl.startsWith("http")) imgUrl else File(imgUrl) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        ItemListRow(
            onClick = onClick,
            enabled = favorite.url != null,
            content = {
                if (imgUrl.isBlank()) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    AsyncImage(
                        model = if (imgUrl.startsWith("http")) imgUrl else File(imgUrl),
                        contentDescription = favorite.name,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(favorite.name, style = MaterialTheme.typography.bodyLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryBadge(itemTypeToCategory(favorite.type))
                        if (itemTypeToCategory(favorite.type) != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            "ID: ${favorite.itemId}" + if (favorite.category != null) " · ${favorite.category}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Same cluster as scan results/details — one shared component.
                ItemActionButtons(
                    isSet = favorite.type == "set",
                    name = favorite.name,
                    id = favorite.itemId,
                    shareUrl = favorite.url,
                    onOpenLink = onOpenLink,
                    isFavorite = true,
                    onToggleFavorite = onRemove,
                    savedInstructionSource = savedInstructionSource,
                    instructionSourceOrder = instructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    onToggleCollected = onToggleCollected,
                    collected = collected,
                    onShareAsImage = {
                        scope.launch {
                            shareCatalogItemAsImage(
                                context,
                                imageModel,
                                favorite.name,
                                "ID: ${favorite.itemId}" + if (favorite.category != null) " · ${favorite.category}" else ""
                            )
                        }
                    }
                )
            }
        )
        if (savedInstructionSource != null && onOpenSavedInstructions != null) {
            AssistChip(
                onClick = onOpenSavedInstructions,
                modifier = Modifier.padding(start = 80.dp, bottom = 8.dp),
                label = {
                    Text(
                        stringResource(R.string.results_saved_instructions, savedInstructionSource),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            )
        }
    }
}
