package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// One shared row used by History, Favorites and the Collection so all three
// lists look identical: each item is its own rounded tile (like Memiarnia's
// lists) — thumbnail + text (+ category badge) on the first line, the action
// cluster on its own line below. Splitting the actions onto a second line
// (rather than squeezing them beside the name in one row) keeps the item
// name readable — the action cluster can need up to 200dp, over half the
// width of a narrow phone screen.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemListRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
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
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickModifier)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                content()
            }
            if (actions != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    actions()
                }
            }
            if (footer != null) {
                footer()
            }
        }
    }
}
