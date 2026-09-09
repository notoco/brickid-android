package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.ScanEntity
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.components.CategoryBadge
import com.tomasz.brickscanner.ui.components.ItemActionButtons
import com.tomasz.brickscanner.ui.components.ItemListRow
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.shareCatalogItemAsImage
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.HistoryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    favoritesViewModel: FavoritesViewModel,
    collectionViewModel: CollectionViewModel,
    instructionSourceOrder: List<String>,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onOpenDetail: (Long) -> Unit
) {
    val history by viewModel.history.collectAsState()
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()
    val collectionParts by collectionViewModel.parts.collectAsState()
    val partsIds = remember(collectionParts) { collectionParts.map { it.id }.toSet() }
    val minifigIds by collectionViewModel.minifigIds.collectAsState()
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<ScanCategory?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteSelectedConfirm by remember { mutableStateOf(false) }
    var pendingUndo by remember { mutableStateOf<List<ScanEntity>>(emptyList()) }

    val filtered = remember(history, query, categoryFilter) {
        history.filter { scan ->
            (categoryFilter == null || matchesCategory(scan, categoryFilter!!)) &&
                (query.isBlank() ||
                    scan.topResultName?.contains(query, ignoreCase = true) == true ||
                    scan.topResultId?.contains(query, ignoreCase = true) == true)
        }
    }

    if (showDeleteSelectedConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteSelectedConfirm = false },
            title = { Text(stringResource(R.string.history_delete_selected_confirm_title, selectedIds.size)) },
            text = { Text(stringResource(R.string.history_delete_selected_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingUndo = history.filter { it.id in selectedIds }
                    viewModel.deleteSelected(selectedIds)
                    selectedIds = emptySet()
                    showDeleteSelectedConfirm = false
                }) { Text(stringResource(R.string.history_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSelectedConfirm = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.history_selected_count, selectedIds.size),
                    style = MaterialTheme.typography.titleMedium
                )
                Row {
                    IconButton(onClick = { showDeleteSelectedConfirm = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.history_delete))
                    }
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.dialog_cancel))
                    }
                }
            }
        } else if (history.isNotEmpty()) {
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
        }

        if (history.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.history_empty))
            }
        } else if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.history_no_results))
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { scan ->
                    HistoryRow(
                        scan = scan,
                        selected = scan.id in selectedIds,
                        selectionMode = selectedIds.isNotEmpty(),
                        favoriteKeys = favoriteKeys,
                        partsIds = partsIds,
                        minifigIds = minifigIds,
                        favoritesViewModel = favoritesViewModel,
                        collectionViewModel = collectionViewModel,
                        instructionSourceOrder = instructionSourceOrder,
                        buySourceOrder = buySourceOrder,
                        onOpenLink = onOpenLink,
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (scan.id in selectedIds) selectedIds - scan.id else selectedIds + scan.id
                            } else {
                                onOpenDetail(scan.id)
                            }
                        },
                        onLongClick = { selectedIds = selectedIds + scan.id },
                        onDelete = {
                            pendingUndo = listOf(scan)
                            viewModel.delete(scan)
                        }
                    )
                }
            }
        }
    }

        if (pendingUndo.isNotEmpty()) {
            val toRestore = pendingUndo
            LaunchedEffect(toRestore) {
                delay(4000)
                if (pendingUndo === toRestore) pendingUndo = emptyList()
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
                        stringResource(R.string.history_deleted_count, toRestore.size),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    TextButton(onClick = {
                        viewModel.undoDelete(toRestore)
                        pendingUndo = emptyList()
                    }) {
                        Text(stringResource(R.string.history_undo))
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    scan: ScanEntity,
    selected: Boolean,
    selectionMode: Boolean,
    favoriteKeys: Set<String>,
    partsIds: Set<String>,
    minifigIds: Set<String>,
    favoritesViewModel: FavoritesViewModel,
    collectionViewModel: CollectionViewModel,
    instructionSourceOrder: List<String>,
    buySourceOrder: List<String>,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    // The scan's top match, decoded the same way the detail screen shows it —
    // gives the row its category badge and the identical action toggles
    // (favorite / add-to-collection / add-to-parts) as Favorites & Collection.
    val top = remember(scan) {
        runCatching { Json.decodeFromString<List<CandidateItem>>(scan.resultsJson).firstOrNull() }.getOrNull()
    }
    val category = top?.let { itemTypeToCategory(it.type) }
        ?: runCatching { ScanCategory.valueOf(scan.category) }.getOrNull()
    val seriesLabel = if (top != null) itemTypeToCategory(top.type)?.label() ?: "" else ""
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    ItemListRow(
        onClick = onClick,
        onLongClick = onLongClick,
        content = {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onClick() })
                Spacer(modifier = Modifier.width(4.dp))
            }
            if (scan.imagePath.isBlank()) {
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
                    // Searched sets carry a remote image URL (img.bricklink.com);
                    // scanned photos are local files.
                    model = if (scan.imagePath.startsWith("http")) scan.imagePath else File(scan.imagePath),
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    scan.topResultName ?: stringResource(R.string.history_no_match),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (category != null) {
                        CategoryBadge(category)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        formatTimestamp(scan.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (top != null && !selectionMode) {
                // Collected items from a history scan fall back to the scan's
                // own photo when the match carries no image of its own
                // (scanned photos are local files alongside the results).
                val collectionImageUrl = top.img_url.ifBlank { scan.imagePath }
                ItemActionButtons(
                    isSet = top.type == "set",
                    name = top.name,
                    id = top.id,
                    shareUrl = top.external_sites.firstOrNull()?.url,
                    onOpenLink = onOpenLink,
                    isFavorite = favoriteKeys.contains(favoriteKey(top)),
                    onToggleFavorite = { favoritesViewModel.toggleFavorite(top) },
                    instructionSourceOrder = instructionSourceOrder,
                    buySourceOrder = buySourceOrder,
                    onToggleCollected = if (top.type == "set" || top.type == "fig") {
                        {
                            collectionViewModel.toggleCollectedItem(
                                id = top.id,
                                name = top.name,
                                imgUrl = collectionImageUrl,
                                series = seriesLabel,
                                type = top.type,
                                url = top.external_sites.firstOrNull()?.url
                            )
                        }
                    } else {
                        {
                            if (top.id in partsIds) collectionViewModel.removePart(top.id)
                            else collectionViewModel.addPart(top.id, top.name, collectionImageUrl)
                        }
                    },
                    collected = if (top.type == "set" || top.type == "fig") top.id in minifigIds else top.id in partsIds,
                    onRemove = onDelete,
                    onShareAsImage = {
                        scope.launch {
                            shareCatalogItemAsImage(
                                context,
                                if (collectionImageUrl.startsWith("http")) collectionImageUrl else File(collectionImageUrl),
                                top.name,
                                "ID: ${top.id}"
                            )
                        }
                    }
                )
            } else if (!selectionMode) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.history_delete))
                }
            }
        }
    )
}

// Auto-mode scans store category="AUTO" regardless of what was actually
// found, so filtering by scan mode alone misses e.g. a part found while
// scanning in Auto — fall back to the top result's real item type.
private fun matchesCategory(scan: ScanEntity, filter: ScanCategory): Boolean {
    if (scan.category == filter.name) return true
    val topType = runCatching {
        Json.decodeFromString<List<CandidateItem>>(scan.resultsJson).firstOrNull()?.type
    }.getOrNull()
    return itemTypeToCategory(topType) == filter
}

// One shared formatter (java.time's is thread-safe) instead of allocating a
// SimpleDateFormat per row per recomposition. minSdk 26 -> java.time is
// available natively, no desugaring needed.
private val TIMESTAMP_FORMATTER = DateTimeFormatter
    .ofPattern("dd.MM.yyyy HH:mm", Locale.getDefault())
    .withZone(ZoneId.systemDefault())

private fun formatTimestamp(ts: Long): String =
    TIMESTAMP_FORMATTER.format(Instant.ofEpochMilli(ts))
