package com.tomasz.brickscanner.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.network.PredictResponse
import com.tomasz.brickscanner.util.compressImageFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Loading : ScanUiState
    data class Success(val imagePath: String, val category: ScanCategory, val response: PredictResponse) : ScanUiState
    data class Error(val technicalMessage: String?) : ScanUiState
}

class ScanViewModel(private val repository: ScanRepository) : ViewModel() {

    var category by mutableStateOf(ScanCategory.AUTO)
        private set

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    fun selectCategory(newCategory: ScanCategory) {
        category = newCategory
    }

    fun submitImage(imageFile: File) {
        _uiState.value = ScanUiState.Loading
        viewModelScope.launch {
            try {
                withContext(Dispatchers.Default) { compressImageFile(imageFile) }
                val response = repository.predict(category, imageFile)
                repository.saveScan(category, imageFile.absolutePath, response)
                _uiState.value = ScanUiState.Success(imageFile.absolutePath, category, response)
            } catch (e: Exception) {
                _uiState.value = ScanUiState.Error(e.message)
            }
        }
    }

    fun reset() {
        _uiState.value = ScanUiState.Idle
    }

    fun sendFeedback(item: CandidateItem, isCorrect: Boolean, onResult: (Boolean) -> Unit) {
        val state = _uiState.value as? ScanUiState.Success ?: return
        val itemRank = state.response.items.indexOf(item).takeIf { it >= 0 } ?: return
        viewModelScope.launch {
            try {
                repository.sendFeedback(
                    listingId = state.response.listing_id,
                    itemId = item.id,
                    itemType = item.type ?: "part",
                    isCorrect = isCorrect,
                    itemRank = itemRank
                )
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }
}
