package com.app.lets_go_app.ui.favorites_screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.lets_go_app.model.IRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val repository: IRepository
) : ViewModel() {
    companion object {
        const val PAGE_SIZE = 10
    }

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    fun refresh() {
        _uiState.update { currentState ->
            currentState.copy(
                favorites = repository.selectFavoriteEvents(currentState.events.map { it.id })
            )
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isEndReached) return
        val lastEventId = state.events.lastOrNull()?.id ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val moreEvents = repository.getFavoriteEventsFrom(lastEventId, PAGE_SIZE)
            if (moreEvents == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val favorites = repository.selectFavoriteEvents(moreEvents.map { it.id })

            _uiState.update { currentState ->
                currentState.copy(
                    events = currentState.events + moreEvents,
                    favorites = currentState.favorites + favorites,
                    isLoading = false,
                    isEndReached = moreEvents.size < PAGE_SIZE
                )
            }
        }
    }

    fun onFavoriteToggled(eventId: Int) {
        val isFavorite = repository.isFavoriteEvent(eventId)
        viewModelScope.launch {
            if (repository.setFavoriteEvent(eventId, !isFavorite)) {
                _uiState.update { currentState ->
                    currentState.copy(favorites = currentState.favorites.filter { it != eventId })
                }
            }
        }
    }
}