package com.tomasz.brickscanner.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.network.CandidateItem
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CandidateItemRow(
    item: CandidateItem,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onFeedback: ((Boolean) -> Unit)? = null,
    feedbackGiven: Boolean? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    savedInstructionSource: String? = null,
    onOpenSavedInstructions: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val primarySite = item.external_sites.firstOrNull()

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = primarySite != null) {
                    primarySite?.let {
                        onOpenLink(item.name, it.url, if (item.type == "set") item.id else null)
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.img_url,
                contentDescription = item.name,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge)
                val idAndCategory = listOfNotNull(
                    stringResource(R.string.results_item_id, item.id),
                    item.category
                ).joinToString(" · ")
                Text(
                    idAndCategory,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable {
                        clipboard.setText(AnnotatedString(item.id))
                        Toast.makeText(context, idCopiedLabel, Toast.LENGTH_SHORT).show()
                    }
                )
            }
            Text(
                "${(item.score * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleMedium
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (onToggleFavorite != null) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(R.string.results_favorite),
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    modifier = Modifier.size(32.dp),
                    onClick = {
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
                    }
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = stringResource(R.string.results_share),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (savedInstructionSource != null && onOpenSavedInstructions != null) {
            AssistChip(
                onClick = onOpenSavedInstructions,
                modifier = Modifier.padding(start = 76.dp, top = 4.dp),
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

        if (onFeedback != null) {
            FlowRow(
                modifier = Modifier.padding(start = 76.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (feedbackGiven) {
                    null -> {
                        AssistChip(
                            onClick = { onFeedback(true) },
                            label = { Text(stringResource(R.string.results_feedback_correct), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = { onFeedback(false) },
                            label = { Text(stringResource(R.string.results_feedback_incorrect), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    true -> AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text(stringResource(R.string.results_feedback_correct)) },
                        leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = AssistChipDefaults.assistChipColors(
                            disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            disabledLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            disabledLeadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    false -> AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text(stringResource(R.string.results_feedback_incorrect)) },
                        leadingIcon = { Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = AssistChipDefaults.assistChipColors(
                            disabledContainerColor = MaterialTheme.colorScheme.errorContainer,
                            disabledLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                            disabledLeadingIconContentColor = MaterialTheme.colorScheme.onErrorContainer
                        )
                    )
                }
            }
        }
    }
}
