package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.ui.label

// Mini version of the Scan screen's Auto/Części/Zestaw/Figurka selector — a
// single "selected segment" pill shown on item rows, so the category reads the
// same everywhere as it does on the main window. Null hides the badge.
@Composable
fun CategoryBadge(category: ScanCategory?, modifier: Modifier = Modifier) {
    val label = category?.label() ?: return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}