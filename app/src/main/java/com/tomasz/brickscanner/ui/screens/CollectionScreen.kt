package com.tomasz.brickscanner.ui.screens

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.CollectedMinifig
import com.tomasz.brickscanner.ui.viewmodel.CatalogFigure
import com.tomasz.brickscanner.ui.viewmodel.CollectionViewModel

// Everything the user collected, laid out like the Favorites/History lists,
// with a series checklist ("co z tej serii jeszcze zostało") one tap away.
// The top app bar (title + scan action) comes from AppRoot.
@Composable
fun CollectionScreen(viewModel: CollectionViewModel) {
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var filterSeries by remember { mutableStateOf<String?>(null) }
    var showChecklist by remember { mutableStateOf(false) }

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
            PartsCollectionTab(viewModel)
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
                        Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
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
                            HorizontalDivider()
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
                        onRemove = { viewModel.removeMinifig(figure.slug) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
}

@Composable
private fun CollectedFigureRow(figure: CollectedMinifig, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (figure.imgUrl.isBlank()) {
            PlaceholderThumbnail()
        } else {
            AsyncImage(
                model = figure.imgUrl,
                contentDescription = figure.name,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(figure.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                "ID: ${figure.slug} · ${figure.series}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (figure.qty > 1) {
            Text(
                "×${figure.qty}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = stringResource(R.string.collection_remove_fig),
                tint = MaterialTheme.colorScheme.error
            )
        }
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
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
private fun PartsCollectionTab(viewModel: CollectionViewModel) {
    val parts by viewModel.parts.collectAsState()
    if (parts.isEmpty()) {
        EmptyState(stringResource(R.string.collection_parts_empty))
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(parts, key = { it.id }) { part ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (part.imgUrl.isBlank()) {
                    PlaceholderThumbnail()
                } else {
                    AsyncImage(
                        model = part.imgUrl,
                        contentDescription = part.name,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(part.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        part.id,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.removePart(part.id) }) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.collection_remove_part),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, modifier = Modifier.padding(32.dp), textAlign = TextAlign.Center)
    }
}