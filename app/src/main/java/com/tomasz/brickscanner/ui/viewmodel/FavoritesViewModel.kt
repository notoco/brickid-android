package com.tomasz.brickscanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.FavoriteEntity
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.SettingsRepository
import com.tomasz.brickscanner.data.SortOrder
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.network.CandidateItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val repository: ScanRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val favorites: StateFlow<List<FavoriteEntity>> = combine(
        repository.observeFavorites(),
        settingsRepository.favoritesSort
    ) { favorites, sort ->
        when (sort) {
            SortOrder.DATE_DESC -> favorites.sortedByDescending { it.addedAt }
            SortOrder.DATE_ASC -> favorites.sortedBy { it.addedAt }
            SortOrder.NAME_ASC -> favorites.sortedBy { it.name.lowercase() }
            // Favorites don't carry a match score — falls back to newest first.
            SortOrder.SCORE_DESC -> favorites.sortedByDescending { it.addedAt }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteKeys: StateFlow<Set<String>> = favorites
        .map { list -> list.map { it.key }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun isFavorite(item: CandidateItem): Boolean = favoriteKeys.value.contains(favoriteKey(item))

    fun toggleFavorite(item: CandidateItem) {
        viewModelScope.launch {
            if (isFavorite(item)) {
                repository.removeFavorite(item)
            } else {
                repository.addFavorite(item)
            }
        }
    }

    fun remove(favorite: FavoriteEntity) {
        viewModelScope.launch { repository.removeFavorite(favorite) }
    }

    fun isSetFavorite(setNumber: String): Boolean = favoriteKeys.value.contains("set:$setNumber")

    /** Toggles a manually searched set (no photo upload, opens on BrickLink) as a favorite. */
    fun toggleSetFavorite(setNumber: String, name: String, url: String, imgUrl: String = "") {
        viewModelScope.launch {
            if (isSetFavorite(setNumber)) {
                repository.removeSetFavorite(setNumber)
            } else {
                repository.addSetFavorite(setNumber, name, url, imgUrl)
            }
        }
    }
}
