package com.tomasz.brickscanner

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import com.tomasz.brickscanner.ui.AppRoot
import com.tomasz.brickscanner.ui.theme.BrickScanTheme

class MainActivity : ComponentActivity() {
    private val sharedImageUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        val app = application as BrickScanApp
        setContent {
            val themeOverride by app.settingsRepository.theme.collectAsState(initial = "system")
            val accent by app.settingsRepository.accent.collectAsState(initial = "green")
            val textScale by app.settingsRepository.textScale.collectAsState(initial = 1f)
            BrickScanTheme(themeOverride = themeOverride, accent = accent, textScale = textScale) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot(
                        repository = app.repository,
                        settingsRepository = app.settingsRepository,
                        backupManager = app.backupManager,
                        minifigCatalogRepository = app.minifigCatalogRepository,
                        collectionRepository = app.collectionRepository,
                        updatesRepository = app.updatesRepository,
                        sharedImageUri = sharedImageUri.value,
                        onSharedImageConsumed = { sharedImageUri.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            sharedImageUri.value = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        }
    }
}
