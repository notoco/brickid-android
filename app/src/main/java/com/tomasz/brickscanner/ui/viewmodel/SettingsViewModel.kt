package com.tomasz.brickscanner.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.BackupManager
import com.tomasz.brickscanner.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val hideFeedback: StateFlow<Boolean> = settingsRepository.hideFeedback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideColors: StateFlow<Boolean> = settingsRepository.hideColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setHideFeedback(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideFeedback(hide) }
    }

    fun setHideColors(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideColors(hide) }
    }

    fun exportBackup(destination: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                backupManager.export(destination)
                onResult(true)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Backup export failed", e)
                onResult(false)
            }
        }
    }

    fun importBackup(source: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                backupManager.import(source)
                onResult(true)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Backup import failed", e)
                onResult(false)
            }
        }
    }
}
