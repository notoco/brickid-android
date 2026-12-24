package com.tomasz.brickscanner.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import compose.icons.TablerIcons
import compose.icons.tablericons.Book
import compose.icons.tablericons.ThumbDown
import compose.icons.tablericons.ThumbUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.itemTypeToCategory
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
    onOpenSavedInstructions: (() -> Unit)? = null,
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onToggleCollected: (() -> Unit)? = null,
    collected: Boolean = false
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val primarySite = item.external_sites.firstOrNull()

    val onOpenSaved = onOpenSavedInstructions
    val showFooter = (savedInstructionSource != null && onOpenSaved != null) || onFeedback != null

    ItemListRow(
        onClick = primarySite?.let {
            { onOpenLink(item.name, it.url, if (item.type == "set") item.id else null) }
        },
        actions = {
            ItemActionButtons(
                isSet = item.type == "set",
                name = item.name,
                id = item.id,
                shareUrl = primarySite?.url,
                onOpenLink = onOpenLink,
                isFavorite = isFavorite,
                onToggleFavorite = onToggleFavorite,
                savedInstructionSource = savedInstructionSource,
                instructionSourceOrder = instructionSourceOrder,
                buySourceOrder = buySourceOrder,
                onToggleCollected = onToggleCollected,
                collected = collected
            )
        },
        footer = if (showFooter) {
            {
                FlowRow(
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
                                Icon(TablerIcons.Book, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                    if (onFeedback != null) {
                        when (feedbackGiven) {
                            null -> {
                                AssistChip(
                                    onClick = { onFeedback(true) },
                                    label = { Text(stringResource(R.string.results_feedback_correct), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(TablerIcons.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                AssistChip(
                                    onClick = { onFeedback(false) },
                                    label = { Text(stringResource(R.string.results_feedback_incorrect), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(TablerIcons.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                            true -> AssistChip(
                                onClick = {},
                                enabled = false,
                                label = { Text(stringResource(R.string.results_feedback_correct)) },
                                leadingIcon = { Icon(TablerIcons.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                                leadingIcon = { Icon(TablerIcons.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
        } else null
    ) {
        // Score sits under the thumbnail (not its own column).
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ItemThumbnail(
                imgUrl = item.img_url,
                description = item.name,
                size = 64.dp,
                contentScale = ContentScale.Fit
            )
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                val category = itemTypeToCategory(item.type)
                if (category != null) {
                    CategoryBadge(category)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    if (category != null) {
                        stringResource(R.string.results_item_id, item.id)
                    } else {
                        listOfNotNull(
                            stringResource(R.string.results_item_id, item.id),
                            item.category
                        ).joinToString(" · ")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable {
                        clipboard.setText(AnnotatedString(item.id))
                        Toast.makeText(context, idCopiedLabel, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}
