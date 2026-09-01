package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.network.CandidateColor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPredictionRow(
    colors: List<CandidateColor>,
    onFeedback: ((CandidateColor, Boolean) -> Unit)? = null,
    feedbackGiven: Map<String, Boolean> = emptyMap()
) {
    if (colors.isEmpty()) return

    Column {
        Text(stringResource(R.string.results_colors_title), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        // Feedback only for the top color guess — asking per chip would be
        // overkill, and the top guess is what actually matters. Kept in the
        // same FlowRow as the color chips so it wraps together with them
        // instead of always starting its own line.
        val topColor = colors.firstOrNull()
        val given = topColor?.let { feedbackGiven[it.id] }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.take(3).forEach { color ->
                SuggestionChip(
                    onClick = {},
                    label = {
                        Text(
                            "${color.name} ${(color.score * 100).roundToInt()}%",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
            if (onFeedback != null && topColor != null) {
                when (given) {
                    null -> {
                        AssistChip(
                            onClick = { onFeedback(topColor, true) },
                            label = { Text(stringResource(R.string.results_feedback_correct), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = { onFeedback(topColor, false) },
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
