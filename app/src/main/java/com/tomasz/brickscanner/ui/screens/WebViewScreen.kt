package com.tomasz.brickscanner.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(url: String) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                webViewClient = WebViewClient()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // Deliberately NOT using useWideViewPort/loadWithOverviewMode: on
                // fixed-layout desktop pages (e.g. BrickLink's) WebView's auto-fit
                // scale calculation is unreliable and can open zoomed in instead of
                // fitted. Default reflow (text wraps to screen width) is more
                // consistent; pinch/double-tap zoom is still available for tables.
                settings.textZoom = 100
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                loadUrl(url)
            }
        }
    )
}
