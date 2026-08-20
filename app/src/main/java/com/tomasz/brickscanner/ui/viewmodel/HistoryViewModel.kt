package com.tomasz.brickscanner.ui.viewmodel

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

    fun clearAll() {
        viewModelScope.launch { repository.clearHistory() }
    }
}
