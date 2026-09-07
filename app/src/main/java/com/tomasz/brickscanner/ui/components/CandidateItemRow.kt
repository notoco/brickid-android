package com.tomasz.brickscanner.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.instructionSources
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
    onOpenSavedInstructions: (() -> Unit)? = null,
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val primarySite = item.external_sites.firstOrNull()

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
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
            // Score sits under the thumbnail (not its own column) and the
            // action buttons run in a row instead of stacked — stacking 3
            // 44dp touch targets made this row much taller than its actual
            // content (image/name/id), leaving a stretched-looking gap.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (item.img_url.isBlank()) {
                    // A manually searched set has no photo — show an icon
                    // placeholder instead of a broken image download.
                    Box(
                        modifier = Modifier
                            .size(64.dp)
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
                        model = item.img_url,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
                if (item.score > 0.0) {
                    Text(
                        "${(item.score * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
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
            // Capped to 2 icons wide so a 3rd (favorite+instructions+share, on
            // a set) wraps to a second row instead of squeezing the name
            // column further — the name is what actually needs the space.
            // IconButton enforces a minimum 48dp touch target regardless of
            // the size() passed below, so the cap here has to fit 2×48dp
            // (with a little slack) — 88dp (2×44dp) was too tight and only
            // fit 1 per row.
            FlowRow(modifier = Modifier.width(100.dp)) {
                if (onToggleFavorite != null) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(R.string.results_favorite),
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (item.type == "set") {
                    var showInstructionsMenu by remember { mutableStateOf(false) }
                    val instructionsTitle = stringResource(R.string.webview_instructions_title, item.name)
                    Box {
                        IconButton(
                            modifier = Modifier.size(48.dp),
                            onClick = { showInstructionsMenu = true }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = stringResource(R.string.webview_find_instructions),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showInstructionsMenu,
                            onDismissRequest = { showInstructionsMenu = false }
                        ) {
                            instructionSources(item.id, instructionSourceOrder).forEach { (sourceName, sourceUrl) ->
                                DropdownMenuItem(
                                    text = { Text(sourceName) },
                                    onClick = {
                                        showInstructionsMenu = false
                                        onOpenLink(instructionsTitle, sourceUrl, item.id)
                                    },
                                    trailingIcon = if (sourceName == savedInstructionSource) {
                                        { Icon(Icons.Filled.Check, contentDescription = null) }
                                    } else null
                                )
                            }
                        }
                    }
                }
                IconButton(
                    modifier = Modifier.size(48.dp),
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
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        val onOpenSaved = onOpenSavedInstructions
        if ((savedInstructionSource != null && onOpenSaved != null) || onFeedback != null) {
            FlowRow(
                // Not indented under the name (like it used to be) — with the
                // saved-instructions chip now sharing this row, it needs the
                // full row width to have a chance of fitting 3 chips on one
                // line instead of wrapping.
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (savedInstructionSource != null && onOpenSaved != null) {
                    AssistChip(
                        onClick = onOpenSaved,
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
}
