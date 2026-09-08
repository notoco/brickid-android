package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// One shared full-width row used by History, Favorites and the Collection so
// all three lists look identical: thumbnail + text (+ category badge) + the
// same action cluster. No card container — the row is the button itself.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    var clickModifier: Modifier = Modifier
    when {
        onClick != null && onLongClick != null -> clickModifier = Modifier.combinedClickable(
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongClick
        )
        onClick != null -> clickModifier = Modifier.clickable(enabled = enabled, onClick = onClick)
        onLongClick != null -> clickModifier = Modifier.combinedClickable(
            enabled = enabled,
            onClick = {},
            onLongClick = onLongClick
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickModifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}