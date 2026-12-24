package com.tomasz.brickscanner.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.data.CollectionRepository
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.network.ExternalSite
import com.tomasz.brickscanner.ui.camera.CodeDetection
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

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
    val frameH: Int,
    // Not seen for a moment — its position is a guess from before the phone moved.
    val stale: Boolean = false
)

class MinifigScanViewModel(
    private val catalogRepository: MinifigCatalogRepository,
    private val collectionRepository: CollectionRepository
) : ViewModel() {
    private val _state = MutableStateFlow(MinifigScanUiState())
    val state: StateFlow<MinifigScanUiState> = _state.asStateFlow()

    // Fires once every time a box code resolves to a NEW figure during this
    // session — the screen plays a sound/vibrates on it. (Saving the figure
    // to the collection is piggy-backed on the same transition, so every
    // repeat scan bumps the qty but doesn't re-trigger feedback.)
    private val _matchEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val matchEvents: SharedFlow<String> = _matchEvents.asSharedFlow()

    // Slug per resolved code is recorded here so the same figure scanned all
    // session long only counts/notifies once until it leaves the frame.
    private val seenSlugs = ConcurrentHashMap.newKeySet<String>()

    // Slugs the user has explicitly tapped "add" on this session — purely for
    // the result card's checkmark; the real source of truth is the collection
    // itself, but a fresh session with nothing scanned yet has no need to
    // read that back.
    private val _addedSlugs = MutableStateFlow<Set<String>>(emptySet())
    val addedSlugs: StateFlow<Set<String>> = _addedSlugs.asStateFlow()

    // Resolution caches: base code -> found item, plus a set of codes already
    // confirmed absent from the catalog. Written from the resolution coroutine
    // (main thread) and read from the analyzer's background thread, so plain
    // HashMaps would race — hence ConcurrentHashMap / concurrent key set.
    private val resolved = ConcurrentHashMap<String, CandidateItem>()
    private val unknown = ConcurrentHashMap.newKeySet<String>()

    // A code stays listed for STICKY_NS after it was last seen, in the order
    // it was first detected — so a figure that flickers out of the frame
    // while the phone moves doesn't vanish and re-jump the list.
    private val lastSeenNanos = ConcurrentHashMap<String, Long>()
    private val firstSeenOrder = ConcurrentHashMap<String, Long>()
    private val lastGeometry = ConcurrentHashMap<String, CodeDetection>()
    // Low-pass filtered vertical position so a chip riding beside its box
    // doesn't shake with every hand tremor.
    private val smoothY = ConcurrentHashMap<String, Float>()
    private val smoothX = ConcurrentHashMap<String, Float>()
    private val orderCounter = AtomicLong()
    private var lastEmitNanos = 0L

    init {
        // Warm the cache as soon as this screen exists, so the first real
        // scan doesn't have to wait on the network.
        viewModelScope.launch {
            runCatching { catalogRepository.getIndex() }
                .onFailure { Log.e("MinifigScanViewModel", "Catalog prefetch failed", it) }
        }
        // The analyzer only reports frames that contain codes, so expiry of
        // stale entries needs its own heartbeat.
        viewModelScope.launch {
            while (true) {
                delay(500)
                refresh()
            }
        }
    }

    fun onCodesDetected(detections: List<CodeDetection>) {
        val now = System.nanoTime()
        detections.forEach { d ->
            lastSeenNanos[d.rawValue] = now
            firstSeenOrder.putIfAbsent(d.rawValue, orderCounter.incrementAndGet())
            lastGeometry[d.rawValue] = d
            smoothX[d.rawValue] = smoothX[d.rawValue]?.let { it + (d.x - it) * 0.3f } ?: d.x
            smoothY[d.rawValue] = smoothY[d.rawValue]?.let { it + (d.y - it) * 0.3f } ?: d.y
            ensureResolved(d.rawValue)
        }
        emitThrottled()
    }

    fun select(code: String) {
        _state.value = _state.value.copy(selectedCode = code)
    }

    fun clearSelection() {
        _state.value = _state.value.copy(selectedCode = null)
    }

    // The only way a scanned figure reaches the collection — tapping its
    // photo on the result card. Bumps qty on every tap, same as re-scanning
    // used to, so tapping again for a genuine second copy still works.
    fun addToCollection(code: String) {
        val item = resolved[code] ?: return
        viewModelScope.launch {
            collectionRepository.upsertMinifig(item.id, item.name, item.img_url, item.category.orEmpty(), item.type, null)
        }
        _addedSlugs.value = _addedSlugs.value + item.id
    }

    private suspend fun resolveFromCatalog(rawCode: String): CandidateItem? {
        val code = extractBaseCode(rawCode)
        val index = runCatching { catalogRepository.getIndex() }
            .onFailure { Log.e("MinifigScanViewModel", "Catalog load failed", it) }
            .getOrDefault(emptyMap())
        val (entry, series) = index[code] ?: return null
        val imageUrl = catalogRepository.imageUrl(entry)
        val searchUrl = "https://www.bricklink.com/catalogList.asp?catType=M&q=" + Uri.encode(entry.name)
        return CandidateItem(
            id = entry.slug,
            name = entry.name,
            img_url = imageUrl,
            external_sites = listOf(ExternalSite("bricklink", searchUrl)),
            category = series,
            type = "fig",
            score = 1.0
        )
    }

    private fun ensureResolved(rawCode: String) {
        if (resolved.containsKey(rawCode) || unknown.contains(rawCode)) return
        unknown.add(rawCode) // provisional — also serves as "request in flight"
        viewModelScope.launch {
            val item = resolveFromCatalog(rawCode)
            if (item != null) {
                resolved[rawCode] = item
                unknown.remove(rawCode)
                // First resolution of this figure in this session: just the
                // sound/haptics confirmation — NOT an automatic collection
                // add. Sweeping a shelf of 20 boxes would otherwise dump all
                // 20 straight into the collection before the user ever
                // decided which ones they actually own; adding now only
                // happens when they tap the figure's photo on the result card.
                if (seenSlugs.add(item.id)) {
                    _matchEvents.tryEmit(item.id)
                }
            }
            // Push the (possibly upgraded) result for this code into the UI.
            refresh()
        }
    }

    // Single-shot resolve for the main Scan screen's always-on barcode
    // auto-detect — reuses the same resolver (and its result cache) as the
    // dedicated multi-box scanner above, but skips its chip/sticky-position
    // tracking since that screen only ever shows one result at a time.
    fun resolveSingle(rawCode: String, onResult: (CandidateItem?) -> Unit) {
        resolved[rawCode]?.let { onResult(it); return }
        viewModelScope.launch {
            val item = resolveFromCatalog(rawCode)
            if (item != null) resolved[rawCode] = item
            onResult(item)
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
        val now = System.nanoTime()
        val selected = _state.value.selectedCode
        val visible = lastSeenNanos.entries
            .filter { now - it.value < STICKY_NS }
            .map { it.key }
            .sortedBy { firstSeenOrder[it] ?: Long.MAX_VALUE }
            .take(MAX_DETECTIONS)
        _state.value = MinifigScanUiState(
            detections = visible.mapNotNull { code ->
                val d = lastGeometry[code] ?: return@mapNotNull null
                MinifigDetection(
                    code = code,
                    item = resolved[code],
                    notInCatalog = unknown.contains(code),
                    x = smoothX[code] ?: d.x,
                    y = smoothY[code] ?: d.y,
                    boxW = d.boxW,
                    boxH = d.boxH,
                    frameW = d.rotW,
                    frameH = d.rotH,
                    stale = now - (lastSeenNanos[code] ?: 0L) > STALE_NS
                )
            },
            selectedCode = selected?.takeIf { it in visible }
        )
    }
}

private const val MAX_DETECTIONS = 5
private const val STICKY_NS = 3_000_000_000L // keep a code listed 3s after it was last seen
private const val STALE_NS = 1_000_000_000L
private const val EMIT_THROTTLE_NS = 80_000_000L // ~12 live position updates per second

private fun extractBaseCode(rawCode: String): String =
    rawCode.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotBlank() } ?: rawCode