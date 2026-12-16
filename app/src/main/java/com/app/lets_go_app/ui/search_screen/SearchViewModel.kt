package com.app.lets_go_app.ui.search_screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.lets_go_app.model.EventType
import com.app.lets_go_app.model.IRepository
import com.app.lets_go_app.model.OrderType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SearchViewModel(
    private val repository: IRepository
) : ViewModel() {
    companion object {
        const val PAGE_SIZE = 10
        const val DEBOUNCE_MS = 400L
    }

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var refreshJob: Job? = null

    init {
        reload()
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        reload(debounce = true)
    }

    fun onSearchSubmitted() = reload()

    fun onTypeToggled(type: EventType) {
        _uiState.update { state ->
            val types = if (type in state.selectedTypes) state.selectedTypes - type
            else state.selectedTypes + type
            state.copy(selectedTypes = types)
        }
        reload()
    }

    fun onOrderSelected(order: OrderType) {
        _uiState.update { state ->
            if (state.orderBy == order) {
                state.copy(isOrderDescending = !state.isOrderDescending)
            } else {
                state.copy(orderBy = order, isOrderDescending = true)
            }
        }
        reload()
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

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update { currentState ->
                currentState.copy(
                    favorites = repository.selectFavoriteEvents(currentState.events.map { it.id })
                )
            }
        }
    }

    private fun reload(debounce: Boolean = false) {
        refreshJob?.cancel()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, scrollResetToken = it.scrollResetToken + 1)
            }
            if (debounce) delay(DEBOUNCE_MS.milliseconds)

            val events = repository.getFilteredEvents(
                filter = _uiState.value.toFilter(),
                count = PAGE_SIZE
            )
            if (events == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val favorites = repository.selectFavoriteEvents(events.map { it.id })

            _uiState.update { currentState ->
                currentState.copy(
                    events = events,
                    favorites = favorites,
                    isLoading = false,
                    isEndReached = events.size < PAGE_SIZE
                )
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isEndReached) return
        val lastEventId = state.events.lastOrNull()?.id ?: return

        refreshJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val moreEvents = repository.getFilteredEventsFrom(
                filter = state.toFilter(),
                fromId = lastEventId,
                count = PAGE_SIZE
            )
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
}