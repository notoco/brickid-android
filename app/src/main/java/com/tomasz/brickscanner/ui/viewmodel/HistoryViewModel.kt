package com.tomasz.brickscanner.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.ScanEntity
import com.tomasz.brickscanner.data.ScanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val repository: ScanRepository) : ViewModel() {

    val history: StateFlow<List<ScanEntity>> = repository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun delete(scan: ScanEntity) {
        viewModelScope.launch { repository.deleteScan(scan) }
    }

    fun deleteSelected(ids: Set<Long>) {
        viewModelScope.launch { repository.deleteScans(ids) }
    }

    fun undoDelete(scans: List<ScanEntity>) {
        viewModelScope.launch { scans.forEach { repository.restoreScan(it) } }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearHistory() }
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
