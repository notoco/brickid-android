package com.tomasz.brickscanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomasz.brickscanner.data.FavoriteEntity
import com.tomasz.brickscanner.data.ScanRepository
import com.tomasz.brickscanner.data.favoriteKey
import com.tomasz.brickscanner.network.CandidateItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(private val repository: ScanRepository) : ViewModel() {

    val favorites: StateFlow<List<FavoriteEntity>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
}
