package com.tomasz.brickscanner.ui.screens

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.getSystemService
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.ui.sourceLabelFor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(
    url: String,
    setId: String? = null,
    onPageChanged: (title: String, url: String) -> Unit = { _, _ -> },
    onSetImageFound: (String) -> Unit = {},
    // Fired once a PDF download starts from a set's page — the file lands in
    // app-private storage so it can be reopened with no connection later.
    onInstructionsPdfDownloaded: (setId: String, sourceUrl: String, sourceName: String, title: String, localPath: String) -> Unit = { _, _, _, _, _ -> }
) {
    val downloadStartedLabel = stringResource(R.string.webview_download_started)
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            // Tracked so a PDF download (which only knows the download URL,
            // not the page it came from) can still be attributed to the
            // right source/title.
            var currentPageUrl = url
            var currentPageTitle = url
            WebView(context).apply {
                // Reports the page actually on screen (not just the link that
                // was first opened) — a source's search page navigates on to
                // the real instructions page from a tap inside the WebView
                // itself, which this WebViewClient still follows by default,
                // but nothing outside the WebView would otherwise know the
                // address changed. The star/share actions in the top bar
                // need that live address, not the original one.
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        super.onPageFinished(view, finishedUrl)
                        if (finishedUrl != null) {
                            currentPageUrl = finishedUrl
                            currentPageTitle = view?.title ?: finishedUrl
                            onPageChanged(currentPageTitle, finishedUrl)
                            // Several sources (BrickLink included) ship their own
                            // <meta name="viewport"> with a low maximum-scale —
                            // fine for reading text, but it caps pinch-zoom well
                            // before a product photo's detail is readable.
                            // Loosening just that cap (not touching
                            // useWideViewPort/loadWithOverviewMode, which stay
                            // off — see settings.textZoom above) keeps the
                            // already-reliable initial fit and only widens how
                            // far zooming in can go from there.
                            evaluateJavascript(
                                """(function(){
                                    var content = 'width=device-width, initial-scale=1.0, maximum-scale=10.0, user-scalable=yes';
                                    var vp = document.querySelector('meta[name="viewport"]');
                                    if (!vp) {
                                        vp = document.createElement('meta');
                                        vp.name = 'viewport';
                                        document.head.appendChild(vp);
                                    }
                                    vp.setAttribute('content', content);
                                })()""",
                                null
                            )
                            // BrickLink set pages serve the catalog image from
                            // img.bricklink.com/ItemImage/... — read its URL off
                            // the DOM so searched sets can carry a thumbnail in
                            // history/favorites without an extra photo step.
                            evaluateJavascript(
                                """(function(){
                                    var imgs = document.querySelectorAll('img');
                                    for (var i = 0; i < imgs.length; i++) {
                                        var s = imgs[i].src || '';
                                        if (s.indexOf('/ItemImage/') !== -1) return s;
                                    }
                                    return '';
                                })()"""
                            ) { result ->
                                val decoded = runCatching { Json.decodeFromString<String>(result) }
                                    .getOrNull().orEmpty()
                                if (decoded.isNotBlank()) onSetImageFound(decoded)
                            }
                            // WorldBricks has no direct per-set URL (the real
                            // page needs a name slug we don't have) — its
                            // "LEGO nr." instructions source link lands here
                            // on a search-results page instead. Each result's
                            // title attribute is "<number> <name>" verbatim
                            // (confirmed live), so a prefix match on the bare
                            // set number picks out the right one and jumps
                            // straight there, same as tapping it by hand.
                            val finishedUri = Uri.parse(finishedUrl)
                            val bareSetNumber = setId?.substringBefore("-")
                            if (finishedUri.host == "www.worldbricks.com" &&
                                finishedUri.path == "/en/all.html" &&
                                !bareSetNumber.isNullOrBlank()
                            ) {
                                val titlePrefix = Json.encodeToString("$bareSetNumber ")
                                evaluateJavascript(
                                    """(function(){
                                        var prefix = $titlePrefix;
                                        var links = document.querySelectorAll('a[title]');
                                        for (var i = 0; i < links.length; i++) {
                                            if (links[i].title.indexOf(prefix) === 0) {
                                                return links[i].getAttribute('href') || '';
                                            }
                                        }
                                        return '';
                                    })()"""
                                ) { hrefResult ->
                                    val href = runCatching { Json.decodeFromString<String>(hrefResult) }
                                        .getOrNull().orEmpty()
                                    if (href.isNotBlank()) {
                                        loadUrl("https://${finishedUri.host}$href")
                                    }
                                }
                            }
                        }
                    }
                }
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
                // WebView doesn't handle file links (e.g. instruction PDFs on
                // Rebrickable) on its own — without this, tapping one just does
                // nothing. Hand it to the system download manager instead.
                setDownloadListener { downloadUrl, userAgent, contentDisposition, mimeType, _ ->
                    val fileName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimeType)
                    // A PDF downloaded off a set's own page is, in practice,
                    // always its building instructions — file it away for
                    // offline use instead of dropping it in public Downloads
                    // with no link back to the set.
                    val isInstructionsPdf = setId != null &&
                        (mimeType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true))
                    val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
                        setMimeType(mimeType)
                        addRequestHeader("User-Agent", userAgent)
                        if (isInstructionsPdf) {
                            setDestinationInExternalFilesDir(context, "instructions", "$setId-$fileName")
                        } else {
                            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        }
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        setTitle(fileName)
                    }
                    runCatching {
                        context.getSystemService<DownloadManager>()?.enqueue(request)
                        Toast.makeText(context, "$downloadStartedLabel $fileName", Toast.LENGTH_SHORT).show()
                        if (isInstructionsPdf && setId != null) {
                            val localFile = context.getExternalFilesDir("instructions")?.resolve("$setId-$fileName")
                            if (localFile != null) {
                                onInstructionsPdfDownloaded(
                                    setId,
                                    currentPageUrl,
                                    sourceLabelFor(currentPageUrl),
                                    currentPageTitle,
                                    localFile.absolutePath
                                )
                            }
                        }
                    }
                }
                loadUrl(url)
            }
        }
    )
}
