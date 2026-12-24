package com.tomasz.brickscanner.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import compose.icons.TablerIcons
import compose.icons.tablericons.Book
import compose.icons.tablericons.Check
import compose.icons.tablericons.ExternalLink
import compose.icons.tablericons.ListCheck
import compose.icons.tablericons.Package
import compose.icons.tablericons.Share
import compose.icons.tablericons.ShoppingCart
import compose.icons.tablericons.Star
import compose.icons.tablericons.Trash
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.ui.buySources
import com.tomasz.brickscanner.ui.instructionSources
import com.tomasz.brickscanner.ui.legoBuilderUrl
import com.tomasz.brickscanner.ui.openInBrowser

// One identical action cluster everywhere (scan results, scan details,
// favorites, the collection): star + (menu) instructions + (menu) buy +
// add-to-collection + share + (collection) remove. The box icon is THE
// collection toggle for every item type — a figurine/set is collected as a
// figurine/set, a brick as a part. Capped to three 48dp icons per line so
// the cluster wraps to at most two tidy lines instead of squeezing the name
// column.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemActionButtons(
    isSet: Boolean,
    name: String,
    id: String,
    shareUrl: String?,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)? = null,
    savedInstructionSource: String? = null,
    instructionSourceOrder: List<String> = ALL_INSTRUCTION_SOURCES,
    buySourceOrder: List<String> = ALL_BUY_SOURCES,
    onToggleCollected: (() -> Unit)? = null,
    collected: Boolean = false,
    onRemove: (() -> Unit)? = null,
    // Callers with a sibling in the same row (e.g. CollectedFigureRow's qty
    // stepper) pass Modifier.weight(1f) instead, so that sibling keeps its
    // own natural width.
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    val context = LocalContext.current
    val instructionsTitle = stringResource(R.string.webview_instructions_title, name)
    val buyTitle = stringResource(R.string.webview_buy_title, name)
    val partsListTitle = stringResource(R.string.webview_parts_list_title, name)
    var showInstructionsMenu by remember { mutableStateOf(false) }
    var showBuyMenu by remember { mutableStateOf(false) }

    // Spans the tile's full width (DESIGN.md) instead of a fixed column, so
    // the icons spread out evenly instead of bunching in one corner.
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.SpaceEvenly) {
        if (onToggleFavorite != null) {
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(48.dp)) {
                Icon(
                    TablerIcons.Star,
                    contentDescription = stringResource(R.string.results_favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        if (isSet) {
            Box {
                IconButton(
                    modifier = Modifier.size(48.dp),
                    onClick = { showInstructionsMenu = true }
                ) {
                    Icon(
                        TablerIcons.Book,
                        contentDescription = stringResource(R.string.webview_find_instructions),
                        modifier = Modifier.size(24.dp)
                    )
                }
                DropdownMenu(
                    expanded = showInstructionsMenu,
                    onDismissRequest = { showInstructionsMenu = false }
                ) {
                    instructionSources(id, instructionSourceOrder).forEach { (sourceName, sourceUrl) ->
                        DropdownMenuItem(
                            text = { Text(sourceName) },
                            onClick = {
                                showInstructionsMenu = false
                                onOpenLink(instructionsTitle, sourceUrl, id)
                            },
                            trailingIcon = if (sourceName == savedInstructionSource) {
                                { Icon(TablerIcons.Check, contentDescription = null) }
                            } else null
                        )
                    }
                }
            }
            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = { openInBrowser(context, legoBuilderUrl(id)) }
            ) {
                Icon(
                    TablerIcons.ExternalLink,
                    contentDescription = stringResource(R.string.lego_builder_open),
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = {
                    // BrickLink's inventory page is a plain public catalog
                    // page (no login/captcha wall, verified live) — opens in
                    // our own WebView like any other catalog link, same as
                    // the set's main BrickLink page.
                    val partsListUrl = "https://www.bricklink.com/catalogItemInv.asp?S=${Uri.encode(id)}"
                    onOpenLink(partsListTitle, partsListUrl, id)
                }
            ) {
                Icon(
                    TablerIcons.ListCheck,
                    contentDescription = stringResource(R.string.results_parts_list),
                    modifier = Modifier.size(24.dp)
                )
            }
            Box {
                IconButton(
                    modifier = Modifier.size(48.dp),
                    onClick = { showBuyMenu = true }
                ) {
                    Icon(
                        TablerIcons.ShoppingCart,
                        contentDescription = stringResource(R.string.results_buy),
                        modifier = Modifier.size(24.dp)
                    )
                }
                DropdownMenu(
                    expanded = showBuyMenu,
                    onDismissRequest = { showBuyMenu = false }
                ) {
                    buySources(id, buySourceOrder).forEach { (sourceName, sourceUrl) ->
                        DropdownMenuItem(
                            text = { Text(sourceName) },
                            onClick = {
                                showBuyMenu = false
                                // Marketplaces aren't BrickLink catalog pages —
                                // no set-specific actions on them.
                                onOpenLink(buyTitle, sourceUrl, null)
                            }
                        )
                    }
                }
            }
        }
        if (onToggleCollected != null) {
            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = { onToggleCollected() }
            ) {
                Icon(
                    TablerIcons.Package,
                    contentDescription = stringResource(R.string.collection_add_figure),
                    tint = if (collected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        IconButton(
            modifier = Modifier.size(48.dp),
            onClick = {
                val shareText = buildString {
                    append(name)
                    append(" (ID: $id)")
                    shareUrl?.let {
                        append("\n")
                        append(it)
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
                TablerIcons.Share,
                contentDescription = stringResource(R.string.results_share),
                modifier = Modifier.size(24.dp)
            )
        }
        if (onRemove != null) {
            IconButton(
                modifier = Modifier.size(48.dp),
                onClick = { onRemove() }
            ) {
                Icon(
                    TablerIcons.Trash,
                    contentDescription = stringResource(R.string.collection_remove_fig),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}