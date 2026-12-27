package com.tomasz.brickscanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tomasz.brickscanner.data.BackupManager
import com.tomasz.brickscanner.data.CollectionRepository
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.data.UpdatesRepository

class ViewModelFactory(
    private val repository: ScanRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    private val minifigCatalogRepository: MinifigCatalogRepository,
    private val collectionRepository: CollectionRepository,
    private val updatesRepository: UpdatesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ScanViewModel::class.java) -> ScanViewModel(repository, settingsRepository) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(repository, settingsRepository) as T
            modelClass.isAssignableFrom(FavoritesViewModel::class.java) -> FavoritesViewModel(repository, settingsRepository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(repository, settingsRepository, backupManager, minifigCatalogRepository, collectionRepository, updatesRepository) as T
            modelClass.isAssignableFrom(MinifigScanViewModel::class.java) ->
                MinifigScanViewModel(minifigCatalogRepository, collectionRepository) as T
            modelClass.isAssignableFrom(CollectionViewModel::class.java) ->
                CollectionViewModel(collectionRepository, minifigCatalogRepository) as T
            modelClass.isAssignableFrom(InstructionLinkViewModel::class.java) ->
                InstructionLinkViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}
