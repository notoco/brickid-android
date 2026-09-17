package com.tomasz.brickscanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.InstructionLinkEntity
import com.tomasz.brickscanner.data.ScanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InstructionLinkViewModel(private val repository: ScanRepository) : ViewModel() {

    // Keyed by setId — at most one saved instructions page per set.
    val links: StateFlow<Map<String, InstructionLinkEntity>> = repository.observeInstructionLinks()
        .map { list -> list.associateBy { it.setId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun save(setId: String, url: String, sourceName: String, title: String) {
        viewModelScope.launch { repository.saveInstructionLink(setId, url, sourceName, title) }
    }

    // Called once a PDF download kicked off from the WebView finishes queuing
    // — merges onto whatever's already saved for the set instead of replacing it.
    fun attachPdf(setId: String, sourceUrl: String, sourceName: String, title: String, localPdfPath: String) {
        viewModelScope.launch { repository.attachInstructionPdf(setId, sourceUrl, sourceName, title, localPdfPath) }
    }

    fun remove(setId: String) {
        viewModelScope.launch { repository.removeInstructionLink(setId) }
    }
}
