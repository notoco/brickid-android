package com.tomasz.brickscanner.ui.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Bottom-anchored message that auto-dismisses after [durationMs] by invoking
 * [onDismiss] (which the caller should use to clear its message state, so the
 * message actually leaves the composition and can be shown again).
 *
 * Usage — inside a root Box:
 *   AutoDismissMessage(message = feedbackMessage, onDismiss = { feedbackMessage = null })
 */
@Composable
fun BoxScope.AutoDismissMessage(
    message: String?,
    durationMs: Long = 2000,
    onDismiss: () -> Unit = {}
) {
    message?.let { text ->
        LaunchedEffect(message) {
            delay(durationMs)
            onDismiss()
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}