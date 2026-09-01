package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.ui.viewmodel.InstructionLinkViewModel

@Composable
fun SavedInstructionsScreen(
    viewModel: InstructionLinkViewModel,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
    val links by viewModel.links.collectAsState()
    val sorted = remember(links) { links.values.sortedByDescending { it.savedAt } }

    if (sorted.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.saved_instructions_empty),
                modifier = Modifier.padding(32.dp)
            )
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(sorted, key = { it.setId }) { link ->
            SavedInstructionRow(
                link = link,
                onClick = { onOpenLink(link.title, link.url, link.setId) },
                onRemove = { viewModel.remove(link.setId) }
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun SavedInstructionRow(link: InstructionLinkEntity, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(link.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                "${link.sourceName} · ${link.setId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Filled.Star,
                contentDescription = stringResource(R.string.saved_instructions_remove),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
