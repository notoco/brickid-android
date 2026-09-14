package com.tomasz.brickscanner.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.CollectedMinifig
import com.tomasz.brickscanner.data.CollectedPart
import com.tomasz.brickscanner.data.CollectionRepository
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// A single figure from the blind-bag catalog, with its collection status
// already resolved — used by the series checklist ("co z tej serii zostało").
data class CatalogFigure(
    val slug: String,
    val name: String,
    val imgUrl: String,
    val series: String,
    val collected: Boolean,
    val qty: Int = 0
)

class CollectionViewModel(
    private val collectionRepository: CollectionRepository,
    private val minifigCatalogRepository: MinifigCatalogRepository
) : ViewModel() {

    val minifigs: StateFlow<List<CollectedMinifig>> = collectionRepository.state
        .map { it.minifigs.sortedByDescending { m -> m.firstSeenAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Ids already on the figures list, so scan-result rows can tint their
    // "add to collection" button the same way the parts list does.
    val minifigIds: StateFlow<Set<String>> = minifigs
        .map { list -> list.map { it.slug }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val parts: StateFlow<List<CollectedPart>> = collectionRepository.state
        .map { it.parts.sortedByDescending { p -> p.addedAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Series present in the collection, name + figure count, most recent first.
    val series: StateFlow<List<Pair<String, Int>>> = minifigs.map { list ->
        list.groupBy { it.series }
            .map { (series, figs) -> series to figs.distinctBy { it.slug }.size }
            .sortedByDescending { (_, count) -> count }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // The currently requested checklist: every catalog figure of one series,
    // ordered alphabetically, with collected ones flagged.
    private val _seriesFigures = MutableStateFlow<List<CatalogFigure>>(emptyList())
    val seriesFigures: StateFlow<List<CatalogFigure>> = _seriesFigures.asStateFlow()

    // Total blind-bag figures per series, lazily resolved from the catalog.
    private val _seriesTotals = MutableStateFlow<Map<String, Int>>(emptyMap())

    // Series -> (distinct figures already collected, total in the catalog) so
    // the collection's series chips can show live "n/total" progress.
    val seriesProgress: StateFlow<Map<String, Pair<Int, Int>>> = combine(minifigs, _seriesTotals) { figs, totals ->
        figs.filter { it.type == null || it.type == "fig" }
            .groupBy { it.series }
            .mapValues { (series, list) ->
                list.distinctBy { it.slug }.size to (totals[series] ?: 0)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val loadedSeries = mutableSetOf<String>()

    init {
        // Keep the open series checklist live: re-resolve checkmarks / counts
        // whenever anything is collected or removed.
        viewModelScope.launch {
            minifigs.collect { reloadSeriesChecklist() }
        }
        // Resolve catalog totals once (cached locally afterward); the chip
        // progress then stays live through seriesProgress above.
        viewModelScope.launch {
            try {
                val index = minifigCatalogRepository.getIndex()
                _seriesTotals.value = index.values
                    .groupBy { it.second }
                    .mapValues { (_, groups) -> groups.map { it.first.slug }.distinct().size }
            } catch (e: Exception) {
                Log.e("CollectionViewModel", "Catalog totals load failed", e)
            }
        }
    }

    fun loadSeries(series: String) {
        loadedSeries += series
        reloadSeriesChecklist()
    }

    // Check / uncheck a figure on the series checklist.
    fun toggleCollected(figure: CatalogFigure) {
        viewModelScope.launch {
            if (figure.collected) {
                collectionRepository.removeMinifig(figure.slug)
            } else {
                collectionRepository.upsertMinifig(figure.slug, figure.name, figure.imgUrl, figure.series)
            }
        }
    }

    private fun reloadSeriesChecklist() {
        val series = loadedSeries.lastOrNull() ?: return
        viewModelScope.launch {
            try {
                val index = minifigCatalogRepository.getIndex()
                val collected = minifigs.value
                    .groupBy { it.slug }
                    .mapValues { (_, figs) -> figs.first().qty }
                val figures = index.values
                    .mapNotNull { (entry, entrySeries) ->
                        if (entrySeries != series) null else entry
                    }
                    .distinctBy { it.slug }
                    .map { entry ->
                        CatalogFigure(
                            slug = entry.slug,
                            name = entry.name,
                            imgUrl = minifigCatalogRepository.imageUrl(entry),
                            series = series,
                            collected = collected.containsKey(entry.slug),
                            qty = collected[entry.slug] ?: 0
                        )
                    }
                    .sortedBy { it.name }
                _seriesFigures.value = figures
            } catch (e: Exception) {
                Log.e("CollectionViewModel", "Series load failed: $series", e)
                _seriesFigures.value = emptyList()
            }
        }
    }

    fun removeMinifig(slug: String) {
        viewModelScope.launch { collectionRepository.removeMinifig(slug) }
    }

    fun setMinifigQty(slug: String, qty: Int) {
        viewModelScope.launch { collectionRepository.setMinifigQty(slug, qty.coerceAtLeast(1)) }
    }

    fun restoreMinifig(figure: CollectedMinifig) {
        viewModelScope.launch { collectionRepository.restoreMinifig(figure) }
    }

    fun restorePart(part: CollectedPart) {
        viewModelScope.launch { collectionRepository.restorePart(part) }
    }

    // Add/remove any normal-scan result (set/figurine) to the collection list.
    fun toggleCollectedItem(
        id: String,
        name: String,
        imgUrl: String,
        series: String,
        type: String? = null,
        url: String? = null
    ) {
        viewModelScope.launch {
            if (minifigIds.value.contains(id)) {
                collectionRepository.removeMinifig(id)
            } else {
                collectionRepository.upsertMinifig(id, name, imgUrl, series, type, url)
            }
        }
    }

    fun addPart(id: String, name: String, imgUrl: String) {
        viewModelScope.launch { collectionRepository.addPart(id, name, imgUrl) }
    }

    fun removePart(id: String) {
        viewModelScope.launch { collectionRepository.removePart(id) }
    }
}