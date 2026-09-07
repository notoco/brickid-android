package com.tomasz.brickscanner.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.network.ExternalSite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface MinifigScanState {
    data object Scanning : MinifigScanState
    data class Found(val item: CandidateItem) : MinifigScanState
    data class NotFound(val code: String) : MinifigScanState
}

class MinifigScanViewModel(private val catalogRepository: MinifigCatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow<MinifigScanState>(MinifigScanState.Scanning)
    val state: StateFlow<MinifigScanState> = _state.asStateFlow()

    // Barcode analysis fires repeatedly on the same frame/code while the
    // camera holds still — ignore repeats of whatever we already resolved.
    // Written from the ML Kit analyzer's background thread and read/reset
    // from the main thread — needs @Volatile for cross-thread visibility.
    @Volatile
    private var lastHandledCode: String? = null

    init {
        // Warm the cache as soon as this screen exists, so the first real
        // scan doesn't have to wait on the network.
        viewModelScope.launch {
            runCatching { catalogRepository.getIndex() }
                .onFailure { Log.e("MinifigScanViewModel", "Catalog prefetch failed", it) }
        }
    }

    fun onCodeDetected(rawCode: String) {
        // The Data Matrix payload is several space-separated fields (base
        // code, factory/batch, and a couple of longer production numbers) —
        // le0pard's catalog only indexes the first one, a 7-digit base code.
        // Using the raw multi-field string as the lookup key would never
        // match anything even for a series the catalog does have.
        val code = extractBaseCode(rawCode)
        if (code == lastHandledCode) return
        lastHandledCode = code
        viewModelScope.launch {
            val index = runCatching { catalogRepository.getIndex() }
                .onFailure { Log.e("MinifigScanViewModel", "Catalog load failed", it) }
                .getOrDefault(emptyMap())
            val match = index[code]
            _state.value = if (match != null) {
                val (entry, series) = match
                val searchUrl = "https://www.bricklink.com/catalogList.asp?catType=M&q=" + Uri.encode(entry.name)
                MinifigScanState.Found(
                    CandidateItem(
                        id = entry.slug,
                        name = entry.name,
                        img_url = catalogRepository.imageUrl(entry),
                        external_sites = listOf(ExternalSite("bricklink", searchUrl)),
                        category = series,
                        type = "fig",
                        score = 1.0
                    )
                )
            } else {
                MinifigScanState.NotFound(code)
            }
        }
    }

    fun reset() {
        lastHandledCode = null
        _state.value = MinifigScanState.Scanning
    }
}

private fun extractBaseCode(rawCode: String): String =
    rawCode.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: rawCode
