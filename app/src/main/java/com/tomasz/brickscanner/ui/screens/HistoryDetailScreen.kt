package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.components.CandidateItemRow
import com.tomasz.brickscanner.ui.viewmodel.HistoryViewModel
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

@Composable
fun HistoryDetailScreen(scanId: Long, viewModel: HistoryViewModel, onOpenLink: (String) -> Unit) {
    val history by viewModel.history.collectAsState()
    val scan = history.find { it.id == scanId }

    if (scan == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.history_not_found))
        }
        return
    }

    val items = remember(scan.resultsJson) {
        runCatching { Json.decodeFromString<List<CandidateItem>>(scan.resultsJson) }.getOrDefault(emptyList())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp)
    ) {
        item {
            AsyncImage(
                model = File(scan.imagePath),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(16.dp))
        }

        items(items) { item ->
            CandidateItemRow(item) {
                item.external_sites.firstOrNull()?.let { site -> onOpenLink(site.url) }
            }
            HorizontalDivider()
        }
    }
}
