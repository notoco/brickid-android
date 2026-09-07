package com.tomasz.brickscanner.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.FavoriteEntity
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.buildWantedListXml
import com.tomasz.brickscanner.data.itemTypeToCategory
import com.tomasz.brickscanner.ui.instructionSources
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    instructionLinks: Map<String, InstructionLinkEntity> = emptyMap(),
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<ScanCategory?>(null) }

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
                (query.isBlank() || fav.name.contains(query, ignoreCase = true))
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
        OutlinedButton(
            onClick = { exportLauncher.launch("brickid-wanted-list.xml") },
            enabled = filtered.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            Text(stringResource(R.string.favorites_export_bricklink, filtered.size))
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
                        instructionSourceOrder = instructionSourceOrder
                    )
                    HorizontalDivider()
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
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = favorite.url != null, onClick = onClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (favorite.imgUrl.isBlank()) {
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
                model = favorite.imgUrl,
                contentDescription = favorite.name,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(favorite.name, style = MaterialTheme.typography.bodyLarge)
                val idAndCategory = listOfNotNull("ID: ${favorite.itemId}", favorite.category).joinToString(" · ")
                Text(
                    idAndCategory,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (favorite.type == "set") {
                var showInstructionsMenu by remember { mutableStateOf(false) }
                val instructionsTitle = stringResource(R.string.webview_instructions_title, favorite.name)
                Box {
                    IconButton(onClick = { showInstructionsMenu = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = stringResource(R.string.webview_find_instructions)
                        )
                    }
                    DropdownMenu(
                        expanded = showInstructionsMenu,
                        onDismissRequest = { showInstructionsMenu = false }
                    ) {
                        instructionSources(favorite.itemId, instructionSourceOrder).forEach { (sourceName, sourceUrl) ->
                            DropdownMenuItem(
                                text = { Text(sourceName) },
                                onClick = {
                                    showInstructionsMenu = false
                                    onOpenLink(instructionsTitle, sourceUrl, favorite.itemId)
                                },
                                trailingIcon = if (sourceName == savedInstructionSource) {
                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                } else null
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = stringResource(R.string.results_favorite),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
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
