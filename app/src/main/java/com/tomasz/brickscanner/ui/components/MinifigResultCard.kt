package com.tomasz.brickscanner.ui.components

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.widget.Toast
import coil.compose.AsyncImage
import compose.icons.TablerIcons
import compose.icons.tablericons.Check
import compose.icons.tablericons.Share
import compose.icons.tablericons.Star
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.network.CandidateItem

// Shows a single resolved minifig (blind-bag Data Matrix/QR code already
// looked up in the catalog) with the same actions everywhere it's used: the
// dedicated multi-box scanner (MinifigScanScreen) and the default Scan
// screen's own always-on barcode auto-detect.
@Composable
fun MinifigResultCard(
    item: CandidateItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    collected: Boolean,
    onAddToCollection: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val addedLabel = stringResource(R.string.minifig_scan_added_to_collection, item.name)
    val primarySite = item.external_sites.firstOrNull()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    // Tapping the photo — not an automatic add on recognition
                    // — is the one thing that puts a scanned figure into the
                    // collection, so sweeping a shelf of boxes doesn't dump
                    // every single one in before the user decides what they
                    // actually want.
                    AsyncImage(
                        model = item.img_url,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onAddToCollection()
                                Toast.makeText(context, addedLabel, Toast.LENGTH_SHORT).show()
                            },
                        contentScale = ContentScale.Fit
                    )
                    if (collected) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).size(22.dp),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(
                                TablerIcons.Check,
                                contentDescription = stringResource(R.string.minifig_scan_in_collection),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(3.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val idAndCategory = listOfNotNull(
                        stringResource(R.string.results_item_id, item.id),
                        item.category
                    ).joinToString(" · ")
                    Text(
                        idAndCategory,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(item.id))
                            Toast.makeText(context, idCopiedLabel, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedIconButton(onClick = onToggleFavorite) {
                    Icon(
                        TablerIcons.Star,
                        contentDescription = stringResource(R.string.results_favorite),
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedIconButton(onClick = {
                    val shareText = buildString {
                        append(item.name)
                        append(" (ID: ${item.id})")
                        primarySite?.let { site ->
                            append("\n")
                            append(site.url)
                        }
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, null))
                }) {
                    Icon(TablerIcons.Share, contentDescription = stringResource(R.string.results_share))
                }
                Spacer(Modifier.weight(1f))
                if (primarySite != null) {
                    Button(onClick = { onOpenLink(item.name, primarySite.url, null) }) {
                        Text(stringResource(R.string.minifig_scan_open_bricklink))
                    }
                }
            }
        }
    }
}
