package com.tomasz.brickscanner.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.ScanEntity
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.data.SortOrder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val repository: ScanRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val history: StateFlow<List<ScanEntity>> = combine(
        repository.observeHistory(),
        settingsRepository.historySort
    ) { scans, sort ->
        when (sort) {
            SortOrder.DATE_DESC -> scans.sortedByDescending { it.timestamp }
            SortOrder.DATE_ASC -> scans.sortedBy { it.timestamp }
            SortOrder.NAME_ASC -> scans.sortedBy { it.topResultName?.lowercase() ?: "" }
            SortOrder.SCORE_DESC -> scans.sortedByDescending { it.topResultScore ?: 0.0 }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun delete(scan: ScanEntity) {
        viewModelScope.launch { repository.deleteScan(scan) }
    }

    /** Logs a manual "search by set number" lookup into the scan history. */
    fun recordSetSearch(setNumber: String, bricklinkUrl: String) {
        viewModelScope.launch { repository.recordSetSearch(setNumber, bricklinkUrl) }
    }

    /** Stamps the searched-set history entry with its BrickLink image/title once loaded. */
    fun stampSetSearch(setNumber: String, imageUrl: String?, title: String?) {
        viewModelScope.launch { repository.stampSetSearch(setNumber, imageUrl, title) }
    }

    fun deleteSelected(ids: Set<Long>) {
        viewModelScope.launch { repository.deleteScans(ids) }
    }

    fun undoDelete(scans: List<ScanEntity>) {
        viewModelScope.launch { scans.forEach { repository.restoreScan(it) } }
    }

    fun clearAll(cleanup: (List<String>) -> Unit = {}) {
        viewModelScope.launch {
            val paths = repository.getAllImagePaths()
            repository.clearHistory()
            cleanup(paths)
        }
    }

    fun sendFeedback(
        listingId: String,
        itemId: String,
        itemType: String,
        isCorrect: Boolean,
        itemRank: Int,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.sendFeedback(listingId, itemId, itemType, isCorrect, itemRank)
                onResult(true)
            } catch (e: Exception) {
                Log.e("HistoryViewModel", "Feedback send failed", e)
                onResult(false)
            }
        }
    }

    fun sendColorFeedback(
        listingId: String,
        colorId: String,
        isCorrect: Boolean,
        colorRank: Int,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.sendColorFeedback(listingId, colorId, isCorrect, colorRank)
                onResult(true)
            } catch (e: Exception) {
                Log.e("HistoryViewModel", "Feedback send failed", e)
                onResult(false)
            }
        }
    }
}
