package com.tomasz.brickscanner.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

// Forces a URL into a real browser, never an app that owns a verified App
// Link for that specific host (e.g. the LEGO Builder app) — not just the
// device's single "default" one, since MATCH_DEFAULT_ONLY returns no usable
// result (just the system disambiguation stub) once more than one browser is
// installed with no default chosen, which would otherwise silently do
// nothing.
//
// A bare "http://" intent (no host) only ever matches genuine browsers — an
// app registered for one specific verified domain doesn't declare a filter
// broad enough to match a hostless query — so querying that tells us exactly
// which installed packages are "real browsers". With one, target it
// directly (zero extra taps); with several, show the system chooser but
// restricted to just that browser set, so a host-specific app can never
// appear as an option even if it's installed.
fun openInBrowser(context: Context, url: String) {
    val pm = context.packageManager
    val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse("http://"))
    val browserPackages = pm.queryIntentActivities(genericIntent, PackageManager.MATCH_DEFAULT_ONLY)
        .mapNotNull { it.activityInfo?.packageName }
        .toSet()
    val targetIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizeUrlCase(url)))
    val launchIntent = when {
        browserPackages.isEmpty() -> targetIntent
        browserPackages.size == 1 -> targetIntent.apply { setPackage(browserPackages.first()) }
        else -> {
            val nonBrowserHandlers = pm.queryIntentActivities(targetIntent, 0)
                .mapNotNull { it.activityInfo }
                .filterNot { it.packageName in browserPackages }
                .map { ComponentName(it.packageName, it.name) }
            Intent.createChooser(targetIntent, null).apply {
                if (nonBrowserHandlers.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, nonBrowserHandlers.toTypedArray())
                }
            }
        }
    }
    runCatching { context.startActivity(launchIntent) }
        .onFailure { Log.e("BrowserUtils", "Failed to open $url", it) }
}

// QR codes often use the "alphanumeric" encoding mode (more compact, so a
// denser payload still scans reliably) which can only represent upper-case
// letters/digits/symbols — LEGO's own instruction-booklet codes come back as
// e.g. "HTTPS://LEGO.COM/GO/38/..." verbatim. Scheme and host are
// case-insensitive per RFC 3986, but Android's intent resolution doesn't
// normalize them on its own, so an all-caps scheme silently matches no
// installed app at all. The path/query are left exactly as scanned since
// those segments (tokens, ids) can be genuinely case-sensitive server-side.
internal fun normalizeUrlCase(url: String): String {
    val uri = Uri.parse(url)
    return uri.buildUpon()
        .scheme(uri.scheme?.lowercase())
        .authority(uri.authority?.lowercase())
        .build()
        .toString()
}
