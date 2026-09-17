package com.tomasz.brickscanner.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.SortOrder
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.MinifigThumbSize
import com.tomasz.brickscanner.ui.label
import com.tomasz.brickscanner.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val hideFeedback by viewModel.hideFeedback.collectAsState()
    val hideColors by viewModel.hideColors.collectAsState()
    val hideFavoritesExport by viewModel.hideFavoritesExport.collectAsState()
    val hideCollectionExport by viewModel.hideCollectionExport.collectAsState()
    val hideResultsExport by viewModel.hideResultsExport.collectAsState()
    val language by viewModel.language.collectAsState()
    val theme by viewModel.theme.collectAsState()
    val defaultCategory by viewModel.defaultScanCategory.collectAsState()
    val shutterSound by viewModel.shutterSound.collectAsState()
    val shutterVibration by viewModel.shutterVibration.collectAsState()
    val instructionSourceOrder by viewModel.instructionSourceOrder.collectAsState()
    val historySort by viewModel.historySort.collectAsState()
    val favoritesSort by viewModel.favoritesSort.collectAsState()
    val minifigThumbSize by viewModel.minifigThumbSize.collectAsState()
    val buySourceOrder by viewModel.buySourceOrder.collectAsState()

    var resultMessage by remember { mutableStateOf<String?>(null) }
    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val successLabel = stringResource(R.string.settings_backup_success)
    val failedLabel = stringResource(R.string.settings_backup_failed)
    val cacheRefreshedLabel = stringResource(R.string.settings_cache_refresh_success)
    val cacheFailedLabel = stringResource(R.string.settings_cache_refresh_failed)
    val importFailedLabel = stringResource(R.string.settings_import_collection_failed)

    val context = LocalContext.current
    val activity = context as? Activity

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { success ->
                resultMessage = if (success) successLabel else failedLabel
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showImportConfirm = true
        }
    }

    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false },
            title = { Text(stringResource(R.string.settings_backup_import_confirm_title)) },
            text = { Text(stringResource(R.string.settings_backup_import_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showImportConfirm = false
                    pendingImportUri?.let { uri ->
                        viewModel.importBackup(uri) { success ->
                            resultMessage = if (success) successLabel else failedLabel
                        }
                    }
                }) { Text(stringResource(R.string.settings_backup_import_confirm_action)) }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirm = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    val importCollectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCollection(uri) { result ->
                resultMessage = if (result != null) {
                    context.getString(R.string.settings_import_collection_result, result.added, result.skipped)
                } else {
                    importFailedLabel
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(stringResource(R.string.settings_display_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        SettingRow(
            title = stringResource(R.string.settings_hide_feedback),
            description = stringResource(R.string.settings_hide_feedback_desc),
            checked = hideFeedback,
            onCheckedChange = viewModel::setHideFeedback
        )
        SettingRow(
            title = stringResource(R.string.settings_hide_colors),
            description = stringResource(R.string.settings_hide_colors_desc),
            checked = hideColors,
            onCheckedChange = viewModel::setHideColors
        )

        SectionDivider()

        Text(stringResource(R.string.settings_export_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SettingRow(
            title = stringResource(R.string.settings_hide_favorites_export),
            description = stringResource(R.string.settings_hide_favorites_export_desc),
            checked = hideFavoritesExport,
            onCheckedChange = viewModel::setHideFavoritesExport
        )
        SettingRow(
            title = stringResource(R.string.settings_hide_collection_export),
            description = stringResource(R.string.settings_hide_collection_export_desc),
            checked = hideCollectionExport,
            onCheckedChange = viewModel::setHideCollectionExport
        )
        SettingRow(
            title = stringResource(R.string.settings_hide_results_export),
            description = stringResource(R.string.settings_hide_results_export_desc),
            checked = hideResultsExport,
            onCheckedChange = viewModel::setHideResultsExport
        )

        SectionDivider()

        Text(stringResource(R.string.settings_language_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val languageOptions = listOf(
            "system" to stringResource(R.string.settings_language_system),
            "pl" to stringResource(R.string.settings_language_pl),
            "en" to stringResource(R.string.settings_language_en)
        )
        languageOptions.forEach { (tag, label) ->
            RadioRow(
                label = label,
                selected = language == tag,
                onClick = {
                    viewModel.setLanguage(tag)
                    val locales = if (tag == "system") {
                        LocaleListCompat.getEmptyLocaleList()
                    } else {
                        LocaleListCompat.forLanguageTags(tag)
                    }
                    AppCompatDelegate.setApplicationLocales(locales)
                    activity?.recreate()
                }
            )
        }

        SectionDivider()

        Text(stringResource(R.string.settings_theme_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val themeOptions = listOf(
            "system" to stringResource(R.string.settings_theme_system),
            "light" to stringResource(R.string.settings_theme_light),
            "dark" to stringResource(R.string.settings_theme_dark)
        )
        themeOptions.forEach { (value, label) ->
            RadioRow(label = label, selected = theme == value, onClick = { viewModel.setTheme(value) })
        }

        SectionDivider()

        Text(stringResource(R.string.settings_scan_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_default_category),
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(4.dp))
        ScanCategory.entries.forEach { cat ->
            RadioRow(
                label = cat.label(),
                selected = defaultCategory == cat,
                onClick = { viewModel.setDefaultScanCategory(cat) }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_minifig_thumb_title),
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.settings_minifig_thumb_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        listOf(
            MinifigThumbSize.SMALL to stringResource(R.string.settings_minifig_thumb_small),
            MinifigThumbSize.MEDIUM to stringResource(R.string.settings_minifig_thumb_medium),
            MinifigThumbSize.LARGE to stringResource(R.string.settings_minifig_thumb_large)
        ).forEach { (size, label) ->
            RadioRow(
                label = label,
                selected = minifigThumbSize == size,
                onClick = { viewModel.setMinifigThumbSize(size) }
            )
        }
        Spacer(Modifier.height(8.dp))
        SettingRow(
            title = stringResource(R.string.settings_shutter_sound),
            description = stringResource(R.string.settings_shutter_sound_desc),
            checked = shutterSound,
            onCheckedChange = viewModel::setShutterSound
        )
        SettingRow(
            title = stringResource(R.string.settings_shutter_vibration),
            description = stringResource(R.string.settings_shutter_vibration_desc),
            checked = shutterVibration,
            onCheckedChange = viewModel::setShutterVibration
        )

        SectionDivider()

        Text(stringResource(R.string.settings_instruction_sources_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.settings_instruction_sources_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        val hiddenSources = ALL_INSTRUCTION_SOURCES.filterNot { it in instructionSourceOrder }
        (instructionSourceOrder + hiddenSources).forEach { name ->
            val enabled = name in instructionSourceOrder
            val position = instructionSourceOrder.indexOf(name)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = enabled,
                    onCheckedChange = { viewModel.setInstructionSourceEnabled(name, it) }
                )
                Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(
                    enabled = enabled && position > 0,
                    onClick = { viewModel.moveInstructionSource(name, -1) }
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = stringResource(R.string.settings_move_up))
                }
                IconButton(
                    enabled = enabled && position < instructionSourceOrder.size - 1,
                    onClick = { viewModel.moveInstructionSource(name, 1) }
                ) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = stringResource(R.string.settings_move_down))
                }
            }
        }

        SectionDivider()

        Text(stringResource(R.string.settings_buy_sources_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.settings_buy_sources_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        val hiddenBuySources = ALL_BUY_SOURCES.filterNot { it in buySourceOrder }
        (buySourceOrder + hiddenBuySources).forEach { name ->
            val enabled = name in buySourceOrder
            val position = buySourceOrder.indexOf(name)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = enabled,
                    onCheckedChange = { viewModel.setBuySourceEnabled(name, it) }
                )
                Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(
                    enabled = enabled && position > 0,
                    onClick = { viewModel.moveBuySource(name, -1) }
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = stringResource(R.string.settings_move_up))
                }
                IconButton(
                    enabled = enabled && position < buySourceOrder.size - 1,
                    onClick = { viewModel.moveBuySource(name, 1) }
                ) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = stringResource(R.string.settings_move_down))
                }
            }
        }

        SectionDivider()

        Text(stringResource(R.string.settings_sort_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_sort_history), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(4.dp))
        sortOptions(includeScore = true).forEach { (value, label) ->
            RadioRow(label = label, selected = historySort == value, onClick = { viewModel.setHistorySort(value) })
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_sort_favorites), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(4.dp))
        sortOptions(includeScore = false).forEach { (value, label) ->
            RadioRow(label = label, selected = favoritesSort == value, onClick = { viewModel.setFavoritesSort(value) })
        }

        SectionDivider()

        Text(stringResource(R.string.settings_backup_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_backup_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        val timestamp = remember { SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) }
        OutlinedButton(
            onClick = { exportLauncher.launch("brickid-backup-$timestamp.zip") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_backup_export))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_backup_import))
        }

        SectionDivider()

        Text(stringResource(R.string.settings_import_collection_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_import_collection_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = {
                importCollectionLauncher.launch(
                    arrayOf("text/xml", "application/xml", "text/csv", "text/comma-separated-values", "*/*")
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_import_collection_button))
        }

        resultMessage?.let { message ->
            LaunchedEffect(message) {
                delay(2500)
                resultMessage = null
            }
            Spacer(Modifier.height(16.dp))
            Text(message, color = MaterialTheme.colorScheme.primary)
        }

        SectionDivider()

        Text(stringResource(R.string.settings_cache_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_cache_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = {
                viewModel.refreshMinifigCatalog { success ->
                    Toast.makeText(
                        context,
                        if (success) cacheRefreshedLabel else cacheFailedLabel,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.settings_cache_refresh))
        }

        SectionDivider()

        val stats by viewModel.stats.collectAsState()
        val collectionStats by viewModel.collectionStats.collectAsState()
        Text(stringResource(R.string.settings_stats_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        StatRow(stringResource(R.string.settings_stats_total_scans), stats.totalScans.toString())
        StatRow(stringResource(R.string.settings_stats_total_favorites), stats.totalFavorites.toString())
        val topCategory = stats.topCategory?.let { raw ->
            runCatching { ScanCategory.valueOf(raw) }.getOrNull()?.label() ?: raw
        }
        if (topCategory != null) {
            StatRow(
                stringResource(R.string.settings_stats_top_category),
                stringResource(R.string.settings_stats_top_category_value, topCategory, stats.topCategoryCount)
            )
        }
        Spacer(Modifier.height(12.dp))
        StatRow(stringResource(R.string.settings_stats_collection_figures), collectionStats.figures.toString())
        StatRow(stringResource(R.string.settings_stats_collection_copies), collectionStats.figureCopies.toString())
        StatRow(stringResource(R.string.settings_stats_collection_sets), collectionStats.sets.toString())
        StatRow(stringResource(R.string.settings_stats_collection_parts), collectionStats.parts.toString())
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun sortOptions(includeScore: Boolean): List<Pair<SortOrder, String>> = buildList {
    add(SortOrder.DATE_DESC to stringResource(R.string.settings_sort_date_desc))
    add(SortOrder.DATE_ASC to stringResource(R.string.settings_sort_date_asc))
    add(SortOrder.NAME_ASC to stringResource(R.string.settings_sort_name))
    if (includeScore) add(SortOrder.SCORE_DESC to stringResource(R.string.settings_sort_score))
}

@Composable
private fun SectionDivider() {
    Spacer(Modifier.height(24.dp))
    HorizontalDivider()
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
