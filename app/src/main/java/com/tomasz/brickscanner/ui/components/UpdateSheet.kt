package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ReleaseInfo
import java.util.Locale

// Same mechanism and the same look as Tuneport's own update sheet
// (assets/updates.js), ported to a Compose bottom sheet — DESIGN.md's
// "wygląda jak z jednej fabryki" rule applies to this screen too, even
// though it isn't (yet) written into DESIGN.md itself.
@Composable
fun UpdateSheet(
    fresh: List<ReleaseInfo>,
    recent: List<ReleaseInfo>,
    progress: String?,
    onInstall: (String) -> Unit,
    onDismissRequest: () -> Unit
) {
    val list = fresh.ifEmpty { recent.take(5) }
    SettingsBottomSheet(onDismissRequest = onDismissRequest) {
        Text(
            if (fresh.isNotEmpty()) {
                stringResource(R.string.update_sheet_title_new, fresh.first().version)
            } else {
                stringResource(R.string.update_sheet_title_changelog)
            },
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))

        if (fresh.isNotEmpty()) {
            var started by remember { mutableStateOf(false) }
            val release = fresh.first()
            Button(
                onClick = {
                    started = true
                    onInstall(release.url!!)
                },
                enabled = !started || progress in listOf("stopped", "failed")
            ) {
                Text(stringResource(R.string.update_button) + sizeSuffix(release.size))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                progressText(progress, started),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        } else if (recent.isEmpty()) {
            Text(
                stringResource(R.string.update_fetch_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }

        list.forEach { release ->
            if (list.size > 1 || fresh.isEmpty()) {
                Text(release.version, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            }
            notesOf(release.notes).forEach { line ->
                Text("•  $line", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun progressText(progress: String?, started: Boolean): String = when {
    !started -> stringResource(R.string.update_closing_notice)
    progress == "ask" -> stringResource(R.string.update_progress_ask)
    progress == "stopped" -> stringResource(R.string.update_progress_stopped)
    progress == "failed" -> stringResource(R.string.update_progress_failed)
    progress == null -> stringResource(R.string.update_progress_downloading)
    progress.toIntOrNull()?.let { it >= 100 } == true -> stringResource(R.string.update_progress_installing)
    else -> stringResource(R.string.update_progress_percent, progress)
}

private fun sizeSuffix(size: Long?): String =
    if (size != null && size > 0) " (${String.format(Locale.getDefault(), "%.1f", size / 1e6)} MB)" else ""

// Drops the "## x.y.z" heading (the version already shows in the sheet's own
// title/header) and turns the rest into a flat bullet list, same as
// Tuneport's own notesOf().
private fun notesOf(notes: String): List<String> =
    notes.split(Regex("\r?\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .map { it.removePrefix("-").removePrefix("*").trim() }
