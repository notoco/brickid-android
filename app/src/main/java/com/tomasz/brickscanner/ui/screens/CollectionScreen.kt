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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.tomasz.brickscanner.data.bricklinkItemImageUrl
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.components.CategoryBadge
import com.tomasz.brickscanner.ui.components.ItemActionButtons
import com.tomasz.brickscanner.ui.components.ItemListRow
import com.tomasz.brickscanner.ui.viewmodel.CatalogFigure
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.shareCatalogItemAsImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Everything collected in ONE list — figurines, sets and parts mixed like
// Favorites & History do, with the same rows + category badge + action
// toggles everywhere. Category filter chips mirror the Scan screen's
// Auto/Części/Zestaw/Figurka selector; picking "Figurki" reveals the
// blind-bag series chips and the series checklist. The top app bar
// (title + scan action) comes from AppRoot.
@Composable
fun CollectionScreen(
    viewModel: CollectionViewModel,
    favoritesViewModel: FavoritesViewModel,
    instructionSourceOrder: List<String>,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    hideBrickLinkExport: Boolean = false
) {
    val minifigs by viewModel.minifigs.collectAsState()
    val parts by viewModel.parts.collectAsState()
    val seriesProgress by viewModel.seriesProgress.collectAsState()
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()

    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<ScanCategory?>(null) }
    var filterSeries by remember { mutableStateOf<String?>(null) }
    var showChecklist by remember { mutableStateOf(false) }
    // Item just removed from the list, waiting for the "cofnij" banner window.
    var pendingUndo by remember { mutableStateOf<CollectionEntry?>(null) }

    val entries = remember(minifigs, parts) {
        buildList {
            minifigs.forEach { add(CollectionEntry.Figure(it)) }
            parts.forEach { add(CollectionEntry.Part(it)) }
        }.sortedByDescending { it.sortAt }
    }

    // Blind-bag series only (figures) — sets added from scans carry their
    // category label as "series" and shouldn't pollute the series filter.
    // Chips show live "collected/total" progress once the catalog is loaded.
    val seriesChips = remember(minifigs, seriesProgress) {
        minifigs
            .filter { m -> m.type == null || m.type == "fig" }
            .groupBy { it.series }
            .map { (s, figs) -> Triple(s, figs.distinctBy { it.slug }.size, seriesProgress[s]?.second ?: 0) }
            .sortedByDescending { (_, collected, _) -> collected }
    }

    // Entire collection -> BrickLink Wanted List XML: figure/set rows as their
    // catalog type (minifigs default to M), parts as P.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportedLabel = stringResource(R.string.favorites_export_success)
    val exportFailedLabel = stringResource(R.string.favorites_export_failed)
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/xml")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val toExport = buildList {
                    minifigs.forEach { m ->
                        add(
                            FavoriteEntity(
                                key = "minifig:${m.slug}",
                                itemId = m.slug,
                                name = m.name,
                                imgUrl = m.imgUrl,
                                category = null,
                                type = m.type ?: "fig",
                                url = m.url,
                                addedAt = m.firstSeenAt
                            )
                        )
                    }
                    parts.forEach { part ->
                        add(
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
                        )
                    }
                }
                val message = withContext(Dispatchers.IO) {
                    runCatching {
                        val xml = buildWantedListXml(
                            toExport,
                            itemQtys = minifigs.associate { m -> m.slug to m.qty }
                        )
                        context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                            ?: error("Cannot open destination")
                    }.fold(onSuccess = { exportedLabel }, onFailure = { exportFailedLabel })
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // A blind-bag series was picked -> one more tap opens the whole-series
    // checklist ("co z tej serii zostało").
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
                CollectionEmpty(stringResource(R.string.collection_series_empty))
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(figures, key = { it.slug }) { figure ->
                        SeriesFigureRow(figure = figure, onClick = { viewModel.toggleCollected(figure) })
                    }
                }
            }
        }
        return
    }

    val filtered = remember(entries, query, categoryFilter, filterSeries) {
        entries.filter { e ->
            (categoryFilter == null || e.category == categoryFilter) &&
                (filterSeries == null || (e is CollectionEntry.Figure && e.figure.series == filterSeries)) &&
                (query.isBlank() || e.name.contains(query, ignoreCase = true) || e.id.contains(query, ignoreCase = true))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        if (entries.isNotEmpty()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.history_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true
            )
            // Category filter chip row — the same four words as the Scan
            // screen's selector.
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null; filterSeries = null; showChecklist = false },
                        label = { Text(stringResource(R.string.history_filter_all)) }
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == ScanCategory.PARTS,
                        onClick = { categoryFilter = if (categoryFilter == ScanCategory.PARTS) null else ScanCategory.PARTS; filterSeries = null; showChecklist = false },
                        label = { Text(stringResource(R.string.category_parts)) }
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == ScanCategory.SETS,
                        onClick = { categoryFilter = if (categoryFilter == ScanCategory.SETS) null else ScanCategory.SETS; filterSeries = null; showChecklist = false },
                        label = { Text(stringResource(R.string.category_sets)) }
                    )
                }
                item {
                    FilterChip(
                        selected = categoryFilter == ScanCategory.FIGS,
                        onClick = {
                            categoryFilter = if (categoryFilter == ScanCategory.FIGS) null else ScanCategory.FIGS
                            filterSeries = null
                            showChecklist = false
                        },
                        label = { Text(stringResource(R.string.category_figs)) }
                    )
                }
            }
            if (categoryFilter == ScanCategory.FIGS && seriesChips.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(seriesChips, key = { it.first }) { chip ->
                        FilterChip(
                            selected = filterSeries == chip.first,
                            onClick = { filterSeries = if (filterSeries == chip.first) null else chip.first; showChecklist = false },
                            label = {
                                Text(
                                    if (chip.third > 0) {
                                        stringResource(R.string.collection_chip_series_progress, chip.first, chip.second, chip.third)
                                    } else {
                                        stringResource(R.string.collection_chip_series, chip.first, chip.second)
                                    }
                                )
                            }
                        )
                    }
                }
                if (filterSeries != null) {
                    TextButton(onClick = { showChecklist = true }, modifier = Modifier.padding(start = 8.dp)) {
                        Text(stringResource(R.string.collection_checklist_button))
                    }
                }
            }
            if (!hideBrickLinkExport && entries.isNotEmpty()) {
                OutlinedButton(
                    onClick = { exportLauncher.launch("brickid-collection-wanted-list.xml") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.collection_export_bricklink, entries.size))
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        when {
            entries.isEmpty() -> CollectionEmpty(stringResource(R.string.collection_empty))
            filtered.isEmpty() -> CollectionEmpty(stringResource(R.string.history_no_results))
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(filtered, key = { it.key }) { entry ->
                    when (entry) {
                        is CollectionEntry.Figure -> CollectedFigureRow(
                            figure = entry.figure,
                            favoriteKeys = favoriteKeys,
                            favoritesViewModel = favoritesViewModel,
                            instructionSourceOrder = instructionSourceOrder,
                            buySourceOrder = buySourceOrder,
                            onOpenLink = onOpenLink,
                            onChangeQty = { qty -> viewModel.setMinifigQty(entry.figure.slug, qty) },
                            onRemove = {
                                pendingUndo = entry
                                viewModel.removeMinifig(entry.figure.slug)
                            }
                        )
                        is CollectionEntry.Part -> PartRow(
                            part = entry.part,
                            favoriteKeys = favoriteKeys,
                            favoritesViewModel = favoritesViewModel,
                            onRemove = {
                                pendingUndo = entry
                                viewModel.removePart(entry.part.id)
                            }
                        )
                    }
                }
            }
        }
    }

        pendingUndo?.let { removed ->
            LaunchedEffect(removed) {
                delay(4000)
                if (pendingUndo === removed) pendingUndo = null
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        stringResource(R.string.collection_removed),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    TextButton(onClick = {
                        when (removed) {
                            is CollectionEntry.Figure -> viewModel.restoreMinifig(removed.figure)
                            is CollectionEntry.Part -> viewModel.restorePart(removed.part)
                        }
                        pendingUndo = null
                    }) {
                        Text(stringResource(R.string.history_undo))
                    }
                }
            }
        }
    }
}

// Figure/set and part rows merged into one typed list entry so the screen can
// keep sections of it together (and LazyColumn keys stay unique per item).
private sealed interface CollectionEntry {
    val sortAt: Long
    val name: String
    val key: String
    val id: String
    val category: ScanCategory

    data class Figure(val figure: CollectedMinifig) : CollectionEntry {
        override val sortAt get() = figure.firstSeenAt
        override val name get() = figure.name
        override val key get() = "fig:${figure.slug}"
        override val id get() = figure.slug
        override val category get() = itemTypeToCategory(figure.type) ?: ScanCategory.FIGS
    }

    data class Part(val part: CollectedPart) : CollectionEntry {
        override val sortAt get() = part.addedAt
        override val name get() = part.name
        override val key get() = "part:${part.id}"
        override val id get() = part.id
        override val category get() = ScanCategory.PARTS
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
    onChangeQty: ((Int) -> Unit)? = null,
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
    // Sets searched by number have no photo of their own — fall back to the
    // deterministic BrickLink CDN thumbnail.
    val imgUrl = remember(figure) {
        figure.imgUrl.ifBlank { bricklinkItemImageUrl(figure.type, figure.slug) }
    }
    val imageModel = remember(imgUrl) { if (imgUrl.startsWith("http")) imgUrl else File(imgUrl) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // Row tap opens the item where it lives (only scan-added collection items
    // carry a link); the action buttons below always work. The item is already
    // in the collection, so the cluster shows the rest of the actions only —
    // no pointless "add to collection" box and no delete duplicate.
    ItemListRow(
        onClick = figure.url?.let { url -> { onOpenLink(figure.name, url, null) } },
        content = {
            FigureThumbnail(imgUrl = imgUrl, description = figure.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(figure.name, style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(itemTypeToCategory(figure.type))
                    if (itemTypeToCategory(figure.type) != null) {
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        "ID: ${figure.slug} · ${figure.series}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Blind-bag figures are quantities, not unique items — the stepper
            // replaces the ×N text in the row so counts can be fixed by hand.
            if (figure.type == null || figure.type == "fig") {
                Spacer(Modifier.width(4.dp))
                QtyStepper(
                    qty = figure.qty,
                    onDecrease = { if (figure.qty > 1) onChangeQty?.invoke(figure.qty - 1) },
                    onIncrease = { onChangeQty?.invoke(figure.qty + 1) }
                )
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
                onRemove = onRemove,
                onShareAsImage = {
                    scope.launch {
                        shareCatalogItemAsImage(
                            context,
                            imageModel,
                            figure.name,
                            "ID: ${figure.slug} · ${figure.series}"
                        )
                    }
                }
            )
        }
    )
}

@Composable
private fun FigureThumbnail(imgUrl: String, description: String) {
    if (imgUrl.isBlank()) {
        PlaceholderThumbnail()
    } else {
        // Items collected straight from a history scan keep the scan's local
        // photo as their thumbnail — let Coil load it as a File, not a URL.
        AsyncImage(
            model = if (imgUrl.startsWith("http")) imgUrl else File(imgUrl),
            contentDescription = description,
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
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
    ItemListRow(onClick = onClick) {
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
    val imageModel = remember(part) { if (part.imgUrl.startsWith("http")) part.imgUrl else File(part.imgUrl) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    ItemListRow {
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
            onRemove = onRemove,
            onShareAsImage = {
                scope.launch {
                    shareCatalogItemAsImage(context, imageModel, part.name, "ID: ${part.id}")
                }
            }
        )
    }
}

@Composable
private fun QtyStepper(qty: Int, onDecrease: () -> Unit, onIncrease: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onDecrease,
            enabled = qty > 1,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                Icons.Filled.Remove,
                contentDescription = stringResource(R.string.collection_qty_decrease),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            qty.toString(),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(24.dp),
            textAlign = TextAlign.Center
        )
        IconButton(
            onClick = onIncrease,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(R.string.collection_qty_increase),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CollectionEmpty(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, modifier = Modifier.padding(32.dp), textAlign = TextAlign.Center)
    }
}