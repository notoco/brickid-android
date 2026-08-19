package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.ui.components.CandidateItemRow
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.viewmodel.ScanUiState
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel
import java.io.File

@Composable
fun ResultsScreen(viewModel: ScanViewModel, onOpenLink: (String) -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val state = uiState as? ScanUiState.Success

    if (state == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp)
    ) {
        item {
            AsyncImage(
                model = File(state.imagePath),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.results_matches, state.category.label()),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
        }

        if (state.response.items.isEmpty()) {
            item {
                Text(stringResource(R.string.results_empty))
            }
        }

        items(state.response.items) { item ->
            CandidateItemRow(item) {
                item.external_sites.firstOrNull()?.let { site -> onOpenLink(site.url) }
            }
            HorizontalDivider()
        }
    }
}
