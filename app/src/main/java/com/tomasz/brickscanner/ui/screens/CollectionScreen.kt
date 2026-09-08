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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.CollectedMinifig
import com.tomasz.brickscanner.data.CollectedPart
import com.tomasz.brickscanner.data.FavoriteEntity
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.buildWantedListXml
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.components.CategoryBadge
import com.tomasz.brickscanner.ui.components.ItemActionButtons
import com.tomasz.brickscanner.ui.components.ItemCard
import com.tomasz.brickscanner.ui.viewmodel.CatalogFigure
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Everything the user collected, in the same card form as History/Favorites —
// each row clickable where it has somewhere to go, with the shared action
// cluster. The top app bar (title + scan action) comes from AppRoot.
@Composable
fun CollectionScreen(
    viewModel: CollectionViewModel,
    favoritesViewModel: FavoritesViewModel,
    instructionSourceOrder: List<String>,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var filterSeries by remember { mutableStateOf<String?>(null) }
    var showChecklist by remember { mutableStateOf(false) }
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text(stringResource(R.string.collection_figures)) }
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text(stringResource(R.string.collection_parts)) }
            )
        }
        if (tab == 1) {
            PartsCollectionTab(
                viewModel = viewModel,
                favoritesViewModel = favoritesViewModel,
                favoriteKeys = favoriteKeys,
                buySourceOrder = buySourceOrder,
                onOpenLink = onOpenLink
            )
            return@Column
        }

        val minifigs by viewModel.minifigs.collectAsState()
        val series by viewModel.series.collectAsState()
        val filtered = remember(minifigs, query, filterSeries) {
            minifigs.filter { fig ->
                (filterSeries == null || fig.series == filterSeries) &&
                    (query.isBlank() || fig.name.contains(query, ignoreCase = true))
            }
        }

        // A series was picked -> one more tap can open the whole-series checklist.
        if (showChecklist && filterSeries != null) {
            val figures by viewModel.seriesFigures.collectAsState()
            LaunchedEffect(filterSeries) { viewModel.loadSeries(filterSeries!!) }
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    IconButton(onClick = { showChecklist = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            filterSeries!!,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            stringResource(
                                R.string.collection_series_progress,
                                figures.count { it.collected },
                                figures.size
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (figures.isEmpty()) {
                    EmptyState(stringResource(R.string.collection_series_empty))
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(figures, key = { it.slug }) { figure ->
                            SeriesFigureRow(figure = figure, onClick = { viewModel.toggleCollected(figure) })
                        }
                    }
                }
            }
            return@Column
        }

        Column(Modifier.fillMaxSize()) {
            if (minifigs.isNotEmpty()) {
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
                            selected = filterSeries == null,
                            onClick = { filterSeries = null; showChecklist = false },
                            label = { Text(stringResource(R.string.history_filter_all)) }
                        )
                    }
                    items(series, key = { it.first }) { (name, count) ->
                        FilterChip(
                            selected = filterSeries == name,
                            onClick = {
                                filterSeries = if (filterSeries == name) null else name
                                showChecklist = false
                            },
                            label = { Text(stringResource(R.string.collection_chip_series, name, count)) }
                        )
                    }
                }
                if (filterSeries != null) {
                    TextButton(onClick = { showChecklist = true }, modifier = Modifier.padding(start = 8.dp)) {
                        Text(stringResource(R.string.collection_checklist_button))
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (minifigs.isEmpty()) {
                EmptyState(stringResource(R.string.collection_empty))
            } else if (filtered.isEmpty()) {
                EmptyState(stringResource(R.string.history_no_results))
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(filtered, key = { it.slug }) { figure ->
                        CollectedFigureRow(
                            figure = figure,
                            favoriteKeys = favoriteKeys,
                            favoritesViewModel = favoritesViewModel,
                            instructionSourceOrder = instructionSourceOrder,
                            buySourceOrder = buySourceOrder,
                            onOpenLink = onOpenLink,
                            onRemove = { viewModel.removeMinifig(figure.slug) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectedFigureRow(
    figure: CollectedMinifig,
    favoriteKeys: Set<String>,
    favoritesViewModel: FavoritesViewModel,
    instructionSourceOrder: List<String>,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onRemove: () -> Unit
) {
    val candidate = remember(figure) {
        CandidateItem(
            id = figure.slug,
            name = figure.name,
            img_url = figure.imgUrl,
            type = figure.type ?: "fig",
            score = 0.0
        )
    }
    val isFavorite = favoriteKeys.contains(favoriteKey(candidate))
    // Row tap opens the item where it lives (only scan-added collection items
    // carry a link); the action buttons below always work.
    ItemCard(
        onClick = figure.url?.let { url -> { onOpenLink(figure.name, url, null) } },
        content = {
            FigureThumbnail(imgUrl = figure.imgUrl, description = figure.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(figure.name, style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(itemTypeToCategory(figure.type))
                    if (itemTypeToCategory(figure.type) != null) {
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        buildString {
                            append("ID: ${figure.slug} · ${figure.series}")
                            if (figure.qty > 1) append(" · ×${figure.qty}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ItemActionButtons(
                isSet = figure.type == "set",
                name = figure.name,
                id = figure.slug,
                shareUrl = figure.url,
                onOpenLink = onOpenLink,
                isFavorite = isFavorite,
                onToggleFavorite = { favoritesViewModel.toggleFavorite(candidate) },
                instructionSourceOrder = instructionSourceOrder,
                buySourceOrder = buySourceOrder,
                onRemove = onRemove
            )
        }
    )
}

@Composable
private fun FigureThumbnail(imgUrl: String, description: String) {
    if (imgUrl.isBlank()) {
        PlaceholderThumbnail()
    } else {
        AsyncImage(
            model = imgUrl,
            contentDescription = description,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun PlaceholderThumbnail() {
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
}

@Composable
private fun SeriesFigureRow(figure: CatalogFigure, onClick: () -> Unit) {
    ItemCard(onClick = onClick) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            AsyncImage(
                model = figure.imgUrl,
                contentDescription = figure.name,
                modifier = Modifier.fillMaxSize().padding(4.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                figure.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (figure.qty > 1) {
                Text(
                    stringResource(R.string.collection_series_qty, figure.qty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (figure.collected) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = stringResource(R.string.collection_collected),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(6.dp).size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PartsCollectionTab(
    viewModel: CollectionViewModel,
    favoritesViewModel: FavoritesViewModel,
    favoriteKeys: Set<String>,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
    val parts by viewModel.parts.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportedLabel = stringResource(R.string.favorites_export_success)
    val exportFailedLabel = stringResource(R.string.favorites_export_failed)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val toExport = parts
                // Same BrickLink Wanted List XML as the Favorites export —
                // parts are stored as type "part", which buildWantedListXml
                // maps to item type P.
                val message = withContext(Dispatchers.IO) {
                    runCatching {
                        val xml = buildWantedListXml(toExport.map { part ->
                            FavoriteEntity(
                                key = "part:${part.id}",
                                itemId = part.id,
                                name = part.name,
                                imgUrl = part.imgUrl,
                                category = null,
                                type = "part",
                                url = null,
                                addedAt = part.addedAt
                            )
                        })
                        context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                            ?: error("Cannot open destination")
                    }.fold(onSuccess = { exportedLabel }, onFailure = { exportFailedLabel })
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (parts.isNotEmpty()) {
            OutlinedButton(
                onClick = { exportLauncher.launch("brickid-parts-wanted-list.xml") },
                enabled = parts.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(stringResource(R.string.collection_export_bricklink, parts.size))
            }
        }
        if (parts.isEmpty()) {
            EmptyState(stringResource(R.string.collection_parts_empty))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(parts, key = { it.id }) { part ->
                    PartRow(
                        part = part,
                        favoriteKeys = favoriteKeys,
                        favoritesViewModel = favoritesViewModel,
                        onRemove = { viewModel.removePart(part.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PartRow(
    part: CollectedPart,
    favoriteKeys: Set<String>,
    favoritesViewModel: FavoritesViewModel,
    onRemove: () -> Unit
) {
    val candidate = remember(part) {
        CandidateItem(
            id = part.id,
            name = part.name,
            img_url = part.imgUrl,
            type = "part",
            score = 0.0
        )
    }
    val isFavorite = favoriteKeys.contains(favoriteKey(candidate))
    ItemCard {
        FigureThumbnail(imgUrl = part.imgUrl, description = part.name)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(part.name, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(ScanCategory.PARTS)
                Spacer(Modifier.width(8.dp))
                Text(
                    part.id,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        ItemActionButtons(
            isSet = false,
            name = part.name,
            id = part.id,
            shareUrl = null,
            onOpenLink = { _, _, _ -> },
            isFavorite = isFavorite,
            onToggleFavorite = { favoritesViewModel.toggleFavorite(candidate) },
            onRemove = onRemove
        )
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, modifier = Modifier.padding(32.dp), textAlign = TextAlign.Center)
    }
}