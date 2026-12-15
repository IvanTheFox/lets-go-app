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

    private fun reload(debounce: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, scrollResetToken = it.scrollResetToken + 1)
            }
            if (debounce) delay(DEBOUNCE_MS)

            val events = repository.getFilteredEvents(
                filter = _uiState.value.toFilter(),
                count = PAGE_SIZE
            )

            _uiState.update { state ->
                if (events == null) {
                    state.copy(isLoading = false)
                } else {
                    state.copy(
                        events = events,
                        isLoading = false,
                        isEndReached = events.size < PAGE_SIZE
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

            val moreEvents = repository.getFilteredEventsFrom(
                filter = state.toFilter(),
                fromId = lastEventId,
                count = PAGE_SIZE
            )

            _uiState.update { current ->
                if (moreEvents == null) {
                    current.copy(isLoading = false)
                } else {
                    current.copy(
                        events = current.events + moreEvents,
                        isLoading = false,
                        isEndReached = moreEvents.size < PAGE_SIZE
                    )
                }
            }
        }
    }
}