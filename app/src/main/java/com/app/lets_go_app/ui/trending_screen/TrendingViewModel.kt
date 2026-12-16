package com.app.lets_go_app.ui.trending_screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.lets_go_app.model.Event
import com.app.lets_go_app.model.IRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TrendingViewModel(
    private val repository: IRepository
) : ViewModel() {
    companion object {
        const val PAGE_SIZE = 10
    }

    private val _uiState = MutableStateFlow(TrendingUiState(isLoading = true))
    val uiState: StateFlow<TrendingUiState> = _uiState.asStateFlow()

    init {
        loadTrendingEvents()
    }

    private fun loadTrendingEvents() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val initialEvents: List<Event>? = repository.getTrendingEvents(count = PAGE_SIZE)
            if (initialEvents == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val favorites = repository.selectFavoriteEvents(initialEvents.map { it.id })

            _uiState.update {
                it.copy(
                    events = initialEvents,
                    favorites = favorites,
                    isLoading = false,
                    isEndReached = initialEvents.size < PAGE_SIZE
                )
            }
        }
    }

    fun loadMoreTrendingEvents() {
        val state = _uiState.value
        if (state.isLoading || state.isEndReached) return

        val lastEventId = state.events.lastOrNull()?.id ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val moreEvents: List<Event>? = repository.getTrendingEventsFrom(fromId = lastEventId, count = PAGE_SIZE)
            if (moreEvents == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val favorites = repository.selectFavoriteEvents(moreEvents.map { it.id })

            _uiState.update { currentState ->
                currentState.copy(
                    events = (currentState.events + moreEvents).distinctBy { it.id },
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
                _uiState.update { state ->
                    state.copy(
                        favorites = if (isFavorite) state.favorites - eventId
                        else state.favorites + eventId
                    )
                }
            }
        }
    }

    fun refreshFavorites() {
        val state = _uiState.value
        if (state.isLoading || state.events.isEmpty()) return

        _uiState.update { currentState ->
            currentState.copy(
                favorites = repository.selectFavoriteEvents(currentState.events.map { it.id })
            )
        }
    }
}