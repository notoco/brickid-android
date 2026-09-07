package com.tomasz.brickscanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.ui.components.PhotoCropper
import com.tomasz.brickscanner.ui.viewmodel.ScanUiState
import com.tomasz.brickscanner.ui.viewmodel.ScanViewModel

@Composable
fun ReviewScreen(
    viewModel: ScanViewModel,
    onConfirmed: () -> Unit,
    onCancel: () -> Unit
) {
    val file = viewModel.pendingImageFile
    if (file == null) {
        LaunchedEffect(Unit) { onCancel() }
        return
    }

    var isCropping by rememberSaveable { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        if (uiState is ScanUiState.Success) onConfirmed()
    }

    if (isCropping) {
        PhotoCropper(
            imageFile = file,
            onConfirm = { cropped ->
                viewModel.pendingImageFile = cropped
                isCropping = false
            },
            onCancel = { isCropping = false }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AsyncImage(
                model = file,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
            if (uiState is ScanUiState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        if (uiState is ScanUiState.Error) {
            // Deliberately NOT showing the raw exception message — technical
            // details (URLs, serializers, file paths) mean nothing to the
            // user. The technical detail is only kept on the state object if
            // anything ever wants to log it.
            Text(
                text = stringResource(R.string.error_unknown),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedIconButton(
                onClick = onCancel,
                enabled = uiState !is ScanUiState.Loading,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(Icons.Filled.Replay, contentDescription = stringResource(R.string.review_retake))
            }
            OutlinedIconButton(
                onClick = { isCropping = true },
                enabled = uiState !is ScanUiState.Loading,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.review_crop))
            }
            FilledIconButton(
                onClick = { viewModel.submitImage(file) },
                enabled = uiState !is ScanUiState.Loading,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = stringResource(R.string.review_use_photo)
                )
            }
        }
    }
}
