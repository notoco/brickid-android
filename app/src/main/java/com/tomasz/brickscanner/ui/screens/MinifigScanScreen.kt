package com.tomasz.brickscanner.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ExperimentalGetImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.ui.camera.BarcodeCameraPreview
import com.tomasz.brickscanner.ui.viewmodel.FavoritesViewModel
import com.tomasz.brickscanner.ui.viewmodel.MinifigScanState
import com.tomasz.brickscanner.ui.viewmodel.MinifigScanViewModel

@OptIn(ExperimentalGetImage::class)
@Composable
fun MinifigScanScreen(
    viewModel: MinifigScanViewModel,
    favoritesViewModel: FavoritesViewModel,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val state by viewModel.state.collectAsState()
    val favoriteKeys by favoritesViewModel.favoriteKeys.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            is MinifigScanState.Scanning -> {
                if (hasCameraPermission) {
                    BarcodeCameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        onCodeDetected = viewModel::onCodeDetected
                    )
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(16.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(
                            stringResource(R.string.minifig_scan_hint),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(stringResource(R.string.scan_camera_permission_message))
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text(stringResource(R.string.scan_grant_permission))
                        }
                    }
                }
            }
            is MinifigScanState.Found -> {
                MinifigResultCard(
                    item = current.item,
                    isFavorite = favoriteKeys.contains(favoriteKey(current.item)),
                    onToggleFavorite = { favoritesViewModel.toggleFavorite(current.item) },
                    onOpenLink = onOpenLink,
                    onScanNext = viewModel::reset
                )
            }
            is MinifigScanState.NotFound -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.minifig_scan_not_found, current.code))
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = viewModel::reset, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.minifig_scan_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun MinifigResultCard(
    item: CandidateItem,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenLink: (title: String, url: String, setId: String?) -> Unit,
    onScanNext: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val idCopiedLabel = stringResource(R.string.results_id_copied)
    val primarySite = item.external_sites.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = item.img_url,
            contentDescription = item.name,
            modifier = Modifier
                .size(240.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(20.dp))
        Text(
            item.name,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        val idAndCategory = listOfNotNull(
            stringResource(R.string.results_item_id, item.id),
            item.category
        ).joinToString(" · ")
        Text(
            idAndCategory,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable {
                clipboard.setText(AnnotatedString(item.id))
                Toast.makeText(context, idCopiedLabel, Toast.LENGTH_SHORT).show()
            }
        )
        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedIconButton(onClick = onToggleFavorite) {
                Icon(
                    if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = stringResource(R.string.results_favorite),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedIconButton(onClick = {
                val shareText = buildString {
                    append(item.name)
                    append(" (ID: ${item.id})")
                    primarySite?.let { site ->
                        append("\n")
                        append(site.url)
                    }
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(shareIntent, null))
            }) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.results_share))
            }
        }

        if (primarySite != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = { onOpenLink(item.name, primarySite.url, null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.minifig_scan_open_bricklink))
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(onClick = onScanNext, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.minifig_scan_next))
        }
    }
}
