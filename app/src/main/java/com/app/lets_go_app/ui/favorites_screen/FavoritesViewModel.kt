package com.app.lets_go_app.ui.favorites_screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.lets_go_app.model.IRepository
import kotlinx.coroutines.Job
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

    private var loadJob: Job? = null

    // Every time the screen opened
    fun refresh() {
        loadJob?.cancel()
        val count = maxOf(PAGE_SIZE, _uiState.value.events.size)
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val events = repository.getFavoriteEvents(count)

            _uiState.update { state ->
                if (events == null) {
                    state.copy(isLoading = false)
                } else {
                    state.copy(
                        events = events,
                        isLoading = false,
                        isEndReached = events.size < count
                    )
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isEndReached) return
        val lastEventId = state.events.lastOrNull()?.id ?: return

        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val more = repository.getFavoriteEventsFrom(lastEventId, PAGE_SIZE)

            _uiState.update { current ->
                if (more == null) {
                    current.copy(isLoading = false)
                } else {
                    current.copy(
                        events = current.events + more,
                        isLoading = false,
                        isEndReached = more.size < PAGE_SIZE
                    )
                }
            }
        }
    }

    fun onFavoriteToggled(eventId: Int) {
        val current = _uiState.value.events.find { it.id == eventId } ?: return
        val newValue = !current.isFavorite

        viewModelScope.launch {
            if (repository.setFavoriteEvent(eventId, newValue)) {
                _uiState.update { state ->
                    state.copy(
                        events = if (newValue) {
                            state.events.map { if (it.id == eventId) it.copy(isFavorite = true) else it }
                        } else {
                            state.events.filterNot { it.id == eventId }
                        }
                    )
                }
            }
        }
    }
}