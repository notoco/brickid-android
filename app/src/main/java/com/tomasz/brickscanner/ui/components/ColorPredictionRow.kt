package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.network.CandidateColor
import kotlin.math.roundToInt

@Composable
fun ColorPredictionRow(colors: List<CandidateColor>) {
    if (colors.isEmpty()) return

    Column {
        Text(stringResource(R.string.results_colors_title), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.take(3).forEach { color ->
                SuggestionChip(
                    onClick = {},
                    label = { Text("${color.name} ${(color.score * 100).roundToInt()}%") }
                )
            }
        }
    }
}
