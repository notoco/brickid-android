package com.tomasz.brickscanner.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.ALL_BUY_SOURCES
import com.tomasz.brickscanner.data.ALL_INSTRUCTION_SOURCES
import com.tomasz.brickscanner.data.BackupManager
import com.tomasz.brickscanner.data.CollectionRepository
import com.tomasz.brickscanner.data.ImportResult
import com.tomasz.brickscanner.data.MinifigCatalogRepository
import com.tomasz.brickscanner.data.MinifigThumbSize
import com.tomasz.brickscanner.data.ScanCategory
import com.tomasz.brickscanner.data.ReleaseInfo
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.data.SortOrder
import com.tomasz.brickscanner.data.UpdateInstaller
import com.tomasz.brickscanner.data.UpdatesRepository
import com.tomasz.brickscanner.data.isNewerVersion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryStats(
    val totalScans: Int,
    val totalFavorites: Int,
    val topCategory: String?,
    val topCategoryCount: Int
)

data class CollectionStats(
    val figures: Int,
    val figureCopies: Int,
    val sets: Int,
    val parts: Int
)

class SettingsViewModel(
    private val repository: ScanRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    private val minifigCatalogRepository: MinifigCatalogRepository,
    private val collectionRepository: CollectionRepository,
    private val updatesRepository: UpdatesRepository
) : ViewModel() {

    val hideFeedback: StateFlow<Boolean> = settingsRepository.hideFeedback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideColors: StateFlow<Boolean> = settingsRepository.hideColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val language: StateFlow<String> = settingsRepository.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    val theme: StateFlow<String> = settingsRepository.theme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    val accent: StateFlow<String> = settingsRepository.accent
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "green")

    val textScale: StateFlow<Float> = settingsRepository.textScale
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1f)

    val defaultScanCategory: StateFlow<ScanCategory> = settingsRepository.defaultScanCategory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScanCategory.AUTO)

    val shutterSound: StateFlow<Boolean> = settingsRepository.shutterSound
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val shutterVibration: StateFlow<Boolean> = settingsRepository.shutterVibration
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val instructionSourceOrder: StateFlow<List<String>> = settingsRepository.instructionSourceOrder
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ALL_INSTRUCTION_SOURCES)

    val lastUsedInstructionSource: StateFlow<String?> = settingsRepository.lastUsedInstructionSource
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val historySort: StateFlow<SortOrder> = settingsRepository.historySort
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SortOrder.DATE_DESC)

    val favoritesSort: StateFlow<SortOrder> = settingsRepository.favoritesSort
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SortOrder.DATE_DESC)

    val minifigThumbSize: StateFlow<MinifigThumbSize> = settingsRepository.minifigThumbSize
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MinifigThumbSize.MEDIUM)

    val buySourceOrder: StateFlow<List<String>> = settingsRepository.buySourceOrder
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ALL_BUY_SOURCES)

    val hideFavoritesExport: StateFlow<Boolean> = settingsRepository.hideFavoritesExport
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideCollectionExport: StateFlow<Boolean> = settingsRepository.hideCollectionExport
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val hideResultsExport: StateFlow<Boolean> = settingsRepository.hideResultsExport
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val checkForUpdates: StateFlow<Boolean> = settingsRepository.checkForUpdates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Last fetched/cached release list (newest first, as GitHub returns it) —
    // seeded from disk so a cold Settings/About screen has something to show
    // before the first network round-trip finishes.
    val updateReleases = MutableStateFlow(updatesRepository.cached())
    val checkingForUpdates = MutableStateFlow(false)

    // null, "ask", a percent as a string, "stopped" or "failed" — mirrors
    // UpdateInstaller's own install progress.
    val updateProgress = UpdateInstaller.progress

    val stats: StateFlow<HistoryStats> = combine(
        repository.observeHistory(),
        repository.observeFavorites()
    ) { scans, favorites ->
        val top = scans.groupingBy { it.category }.eachCount().maxByOrNull { it.value }
        HistoryStats(
            totalScans = scans.size,
            totalFavorites = favorites.size,
            topCategory = top?.key,
            topCategoryCount = top?.value ?: 0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryStats(0, 0, null, 0))

    val collectionStats: StateFlow<CollectionStats> = collectionRepository.state
        .map { s ->
            CollectionStats(
                figures = s.minifigs.distinctBy { it.slug }.size,
                figureCopies = s.minifigs.sumOf { it.qty },
                sets = s.minifigs.count { it.type == "set" },
                parts = s.parts.size
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionStats(0, 0, 0, 0))

    fun setHideFeedback(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideFeedback(hide) }
    }

    fun setHideColors(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideColors(hide) }
    }

    // Applying the language takes effect via AppCompatDelegate at the call
    // site (needs an Activity to recreate) — this just persists the choice.
    fun setLanguage(languageTag: String) {
        viewModelScope.launch { settingsRepository.setLanguage(languageTag) }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch { settingsRepository.setTheme(theme) }
    }

    fun setAccent(accentKey: String) {
        viewModelScope.launch { settingsRepository.setAccent(accentKey) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { settingsRepository.setTextScale(scale) }
    }

    fun setDefaultScanCategory(category: ScanCategory) {
        viewModelScope.launch { settingsRepository.setDefaultScanCategory(category) }
    }

    fun setShutterSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShutterSound(enabled) }
    }

    fun setShutterVibration(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShutterVibration(enabled) }
    }

    fun setLastUsedInstructionSource(name: String) {
        viewModelScope.launch { settingsRepository.setLastUsedInstructionSource(name) }
    }

    fun setInstructionSourceEnabled(name: String, enabled: Boolean) {
        viewModelScope.launch {
            val current = instructionSourceOrder.value
            val updated = if (enabled) {
                if (name in current) current else current + name
            } else {
                current - name
            }
            settingsRepository.setInstructionSourceOrder(updated)
        }
    }

    fun setInstructionSourceOrder(order: List<String>) {
        viewModelScope.launch { settingsRepository.setInstructionSourceOrder(order) }
    }

    fun setHistorySort(order: SortOrder) {
        viewModelScope.launch { settingsRepository.setHistorySort(order) }
    }

    fun setFavoritesSort(order: SortOrder) {
        viewModelScope.launch { settingsRepository.setFavoritesSort(order) }
    }

    fun setMinifigThumbSize(size: MinifigThumbSize) {
        viewModelScope.launch { settingsRepository.setMinifigThumbSize(size) }
    }

    fun setBuySourceEnabled(name: String, enabled: Boolean) {
        viewModelScope.launch {
            val current = buySourceOrder.value
            val updated = if (enabled) {
                if (name in current) current else current + name
            } else {
                current - name
            }
            settingsRepository.setBuySourceOrder(updated)
        }
    }

    fun setBuySourceOrder(order: List<String>) {
        viewModelScope.launch { settingsRepository.setBuySourceOrder(order) }
    }

    fun setHideFavoritesExport(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideFavoritesExport(hide) }
    }

    fun setHideCollectionExport(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideCollectionExport(hide) }
    }

    fun setHideResultsExport(hide: Boolean) {
        viewModelScope.launch { settingsRepository.setHideResultsExport(hide) }
    }

    fun setCheckForUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCheckForUpdates(enabled) }
    }

    // Only the releases newer than [currentVersion], newest first — what the
    // update sheet shows as "there's a new version" (DESIGN.md: Tuneport's
    // own newerThan()/newVersions()).
    fun newerReleases(currentVersion: String): List<ReleaseInfo> =
        updateReleases.value.filter { it.url != null && isNewerVersion(it.version, currentVersion) }

    // Re-asks GitHub right away (the update sheet's own manual check) —
    // unlike the automatic once-a-day one in AppRoot, this always hits the
    // network so a tap in Settings/About never shows a stale answer.
    fun checkForUpdatesNow() {
        viewModelScope.launch {
            checkingForUpdates.value = true
            try {
                updateReleases.value = updatesRepository.refresh()
                settingsRepository.setUpdatesCheckedAt(System.currentTimeMillis())
            } catch (e: Exception) {
                Log.w("SettingsViewModel", "Update check failed", e)
            } finally {
                checkingForUpdates.value = false
            }
        }
    }

    fun installUpdate(context: Context, url: String) {
        UpdateInstaller.install(context.applicationContext, url)
    }

    fun refreshMinifigCatalog(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                minifigCatalogRepository.getIndex(forceRefresh = true)
                onResult(true)
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Minifig catalog refresh failed", e)
                onResult(false)
            }
        }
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

    // Additive import from a BrickLink XML (set/part inventory or wanted
    // list) or Rebrickable Set/Part List CSV — unlike backup restore, this
    // never touches history/favorites/settings and never removes anything
    // already in the collection.
    fun importCollection(source: Uri, onResult: (ImportResult?) -> Unit) {
        viewModelScope.launch {
            try {
                onResult(collectionRepository.importFromFile(source))
            } catch (e: Exception) {
                Log.e("SettingsViewModel", "Collection import failed", e)
                onResult(null)
            }
        }
    }
}
