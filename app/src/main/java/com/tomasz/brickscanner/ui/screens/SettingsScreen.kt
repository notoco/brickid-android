package com.tomasz.brickscanner.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ScanCategory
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
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var showImportConfirm by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val successLabel = stringResource(R.string.settings_backup_success)
    val failedLabel = stringResource(R.string.settings_backup_failed)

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

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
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

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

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

        resultMessage?.let { message ->
            LaunchedEffect(message) {
                delay(2500)
                resultMessage = null
            }
            Spacer(Modifier.height(16.dp))
            Text(message, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

        val stats by viewModel.stats.collectAsState()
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
    }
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
