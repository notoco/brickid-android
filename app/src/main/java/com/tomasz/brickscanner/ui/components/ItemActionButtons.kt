package com.tomasz.brickscanner.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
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
    onRemove: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val instructionsTitle = stringResource(R.string.webview_instructions_title, name)
    val buyTitle = stringResource(R.string.webview_buy_title, name)
    val partsListTitle = stringResource(R.string.webview_parts_list_title, name)
    var showInstructionsMenu by remember { mutableStateOf(false) }
    var showBuyMenu by remember { mutableStateOf(false) }

    // Widened from 150dp (3 icons/row) to fit 4: a set's max icon count is 8
    // now (favorite, instructions, LEGO Builder, buy, parts list, collect,
    // share, remove) — at 4/row that's two full, even rows instead of an
    // awkward trailing single icon, the same wrap v1.10.1 fixed before.
    FlowRow(modifier = Modifier.width(200.dp)) {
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
        if (isSet) {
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
                    instructionSources(id, instructionSourceOrder).forEach { (sourceName, sourceUrl) ->
                        DropdownMenuItem(
                            text = { Text(sourceName) },
                            onClick = {
                                showInstructionsMenu = false
                                onOpenLink(instructionsTitle, sourceUrl, id)
                            },
                            trailingIcon = if (sourceName == savedInstructionSource) {
                                { Icon(Icons.Filled.Check, contentDescription = null) }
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
                    Icons.Filled.OpenInBrowser,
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
                    Icons.Filled.Checklist,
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
                        Icons.Filled.ShoppingCart,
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
                    Icons.Filled.Inventory2,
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
                Icons.Filled.Share,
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
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.collection_remove_fig),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}