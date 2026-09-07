package com.tomasz.brickscanner.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.network.ExternalSite
import com.tomasz.brickscanner.ui.camera.CodeDetection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class MinifigScanUiState(
    // Every code currently in the camera frame, with the figure it resolved
    // to (null when the code is unknown) and its screen anchor.
    val detections: List<MinifigDetection> = emptyList(),
    // The detection opened in the bottom action card ("+" over a chip).
    val selectedCode: String? = null
)

data class MinifigDetection(
    val code: String,
    val item: CandidateItem?,
    val notInCatalog: Boolean,
    val x: Float,
    val y: Float,
    val boxW: Float,
    val boxH: Float,
    val frameW: Int,
    val frameH: Int
)

class MinifigScanViewModel(private val catalogRepository: MinifigCatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow(MinifigScanUiState())
    val state: StateFlow<MinifigScanUiState> = _state.asStateFlow()

    // Resolution caches: base code -> found item, plus a set of codes already
    // confirmed absent from the catalog. Written from the resolution coroutine
    // (main thread) and read from the analyzer's background thread, so plain
    // HashMaps would race — hence ConcurrentHashMap / concurrent key set.
    private val resolved = ConcurrentHashMap<String, CandidateItem>()
    private val unknown = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var lastFrame: List<CodeDetection> = emptyList()
    private var lastEmitNanos = 0L

    init {
        // Warm the cache as soon as this screen exists, so the first real
        // scan doesn't have to wait on the network.
        viewModelScope.launch {
            runCatching { catalogRepository.getIndex() }
                .onFailure { Log.e("MinifigScanViewModel", "Catalog prefetch failed", it) }
        }
    }

    fun onCodesDetected(detections: List<CodeDetection>) {
        lastFrame = detections
        detections.forEach { ensureResolved(it.rawValue) }
        emitThrottled()
    }

    fun select(code: String) {
        _state.value = _state.value.copy(selectedCode = code)
    }

    fun clearSelection() {
        _state.value = _state.value.copy(selectedCode = null)
    }

    private fun ensureResolved(rawCode: String) {
        if (resolved.containsKey(rawCode) || unknown.contains(rawCode)) return
        unknown.add(rawCode) // provisional — also serves as "request in flight"
        viewModelScope.launch {
            val code = extractBaseCode(rawCode)
            val index = runCatching { catalogRepository.getIndex() }
                .onFailure { Log.e("MinifigScanViewModel", "Catalog load failed", it) }
                .getOrDefault(emptyMap())
            val match = index[code]
            if (match != null) {
                val (entry, series) = match
                val searchUrl = "https://www.bricklink.com/catalogList.asp?catType=M&q=" + Uri.encode(entry.name)
                resolved[rawCode] = CandidateItem(
                    id = entry.slug,
                    name = entry.name,
                    img_url = catalogRepository.imageUrl(entry),
                    external_sites = listOf(ExternalSite("bricklink", searchUrl)),
                    category = series,
                    type = "fig",
                    score = 1.0
                )
                unknown.remove(rawCode)
            }
            // Push the (possibly upgraded) result for this code into the UI.
            refresh()
        }
    }

    private fun emitThrottled() {
        val now = System.nanoTime()
        if (now - lastEmitNanos >= EMIT_THROTTLE_NS) {
            lastEmitNanos = now
            refresh()
        }
    }

    @Synchronized
    private fun refresh() {
        val frame = lastFrame
        val selected = _state.value.selectedCode
        // Keep the opened chip (if still on screen) and the ones closest to
        // the frame center first, then cap the total so chips never flood the
        // view when an entire case is in frame.
        val sorted = frame.sortedWith(
            compareByDescending<CodeDetection> { it.rawValue == selected }
                .thenBy { abs(it.x - 0.5f) + abs(it.y - 0.5f) }
        )
        _state.value = MinifigScanUiState(
            detections = sorted.take(MAX_DETECTIONS).map { d ->
                MinifigDetection(
                    code = d.rawValue,
                    item = resolved[d.rawValue],
                    notInCatalog = unknown.contains(d.rawValue),
                    x = d.x,
                    y = d.y,
                    boxW = d.boxW,
                    boxH = d.boxH,
                    frameW = d.rotW,
                    frameH = d.rotH
                )
            },
            selectedCode = selected?.takeIf { s -> frame.any { it.rawValue == s } }
        )
    }
}

private const val MAX_DETECTIONS = 5
private const val EMIT_THROTTLE_NS = 80_000_000L // ~12 live position updates per second

private fun extractBaseCode(rawCode: String): String =
    rawCode.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: rawCode