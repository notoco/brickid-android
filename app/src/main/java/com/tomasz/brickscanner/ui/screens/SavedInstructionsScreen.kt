package com.tomasz.brickscanner.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.OfflinePin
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.ui.viewmodel.InstructionLinkViewModel
import java.io.File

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

    val context = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(sorted, key = { it.setId }) { link ->
            // Prefer the offline copy when it's actually still there on disk
            // (a manual file-manager cleanup or reinstall could remove it
            // without the app knowing) — otherwise fall back to the live page.
            val offlineFile = link.localPdfPath?.let { File(it) }?.takeIf { it.exists() }
            SavedInstructionRow(
                link = link,
                hasOfflineCopy = offlineFile != null,
                onClick = {
                    if (offlineFile != null) {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", offlineFile)
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure { onOpenLink(link.title, link.url, link.setId) }
                    } else {
                        onOpenLink(link.title, link.url, link.setId)
                    }
                },
                onRemove = { viewModel.remove(link.setId) }
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun SavedInstructionRow(
    link: InstructionLinkEntity,
    hasOfflineCopy: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (hasOfflineCopy) Icons.Filled.OfflinePin else Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = if (hasOfflineCopy) stringResource(R.string.saved_instructions_offline) else null,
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
