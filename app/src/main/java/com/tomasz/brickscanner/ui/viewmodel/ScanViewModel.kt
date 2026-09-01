package com.tomasz.brickscanner.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.network.CandidateColor
import com.tomasz.brickscanner.network.CandidateItem
import com.tomasz.brickscanner.network.PredictResponse
import com.tomasz.brickscanner.util.compressImageFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data object Loading : ScanUiState
    data class Success(val imagePath: String, val category: ScanCategory, val response: PredictResponse) : ScanUiState
    data class Error(val technicalMessage: String?) : ScanUiState
}

class ScanViewModel(
    private val repository: ScanRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    var category by mutableStateOf(ScanCategory.AUTO)
        private set

    // True once the user has picked a category tab themselves — guards the
    // async default-category load below from clobbering a quick manual pick.
    private var userChangedCategory = false

    init {
        viewModelScope.launch {
            val default = settingsRepository.defaultScanCategory.first()
            if (!userChangedCategory) category = default
        }
    }

    // Holds the captured/picked/shared photo awaiting user review (and
    // optional crop) before it's actually sent to the API.
    var pendingImageFile by mutableStateOf<File?>(null)

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    // itemId -> whether it was marked correct, so the UI can show what was
    // already answered instead of letting you tap the same chip forever.
    private val _feedbackGiven = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val feedbackGiven: StateFlow<Map<String, Boolean>> = _feedbackGiven.asStateFlow()

    // colorId -> whether it was marked correct.
    private val _colorFeedbackGiven = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val colorFeedbackGiven: StateFlow<Map<String, Boolean>> = _colorFeedbackGiven.asStateFlow()

    private val _isBroadening = MutableStateFlow(false)
    val isBroadening: StateFlow<Boolean> = _isBroadening.asStateFlow()

    fun selectCategory(newCategory: ScanCategory) {
        userChangedCategory = true
        category = newCategory
    }

    fun submitImage(imageFile: File) {
        _uiState.value = ScanUiState.Loading
        _feedbackGiven.value = emptyMap()
        _colorFeedbackGiven.value = emptyMap()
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

    // Re-queries with a wider top_k / lower min_similarity than the default
    // search — kept as a separate in-place refresh (not a uiState.Loading
    // transition) so a failure just leaves the existing results on screen
    // instead of stranding the user on an indefinite spinner.
    fun broadenSearch() {
        val state = _uiState.value as? ScanUiState.Success ?: return
        val file = File(state.imagePath)
        viewModelScope.launch {
            _isBroadening.value = true
            try {
                val response = repository.predict(state.category, file, broaden = true)
                _uiState.value = ScanUiState.Success(state.imagePath, state.category, response)
            } catch (e: Exception) {
                Log.e("ScanViewModel", "Broaden search failed", e)
            } finally {
                _isBroadening.value = false
            }
        }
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
                _feedbackGiven.update { it + (item.id to isCorrect) }
                onResult(true)
            } catch (e: Exception) {
                Log.e("ScanViewModel", "Feedback send failed", e)
                onResult(false)
            }
        }
    }

    fun sendColorFeedback(color: CandidateColor, isCorrect: Boolean, onResult: (Boolean) -> Unit) {
        val state = _uiState.value as? ScanUiState.Success ?: return
        val colorRank = state.response.colors.indexOf(color).takeIf { it >= 0 } ?: return
        viewModelScope.launch {
            try {
                repository.sendColorFeedback(
                    listingId = state.response.listing_id,
                    colorId = color.id,
                    isCorrect = isCorrect,
                    colorRank = colorRank
                )
                _colorFeedbackGiven.update { it + (color.id to isCorrect) }
                onResult(true)
            } catch (e: Exception) {
                Log.e("ScanViewModel", "Feedback send failed", e)
                onResult(false)
            }
        }
    }
}
