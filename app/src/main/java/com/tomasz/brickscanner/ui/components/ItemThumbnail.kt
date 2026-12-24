package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import compose.icons.TablerIcons
import compose.icons.tablericons.Search
import java.io.File

// The same thumbnail tile everywhere an item shows a photo: history, favorites,
// collection and candidate rows. Local scan photos are files, searched/catalog
// items are remote URLs — Coil needs to be told which.
@Composable
fun ItemThumbnail(
    imgUrl: String,
    description: String?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderIcon: ImageVector = TablerIcons.Search
) {
    if (imgUrl.isBlank()) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                placeholderIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        AsyncImage(
            model = if (imgUrl.startsWith("http")) imgUrl else File(imgUrl),
            contentDescription = description,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = contentScale
        )
    }
}
