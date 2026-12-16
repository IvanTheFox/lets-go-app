package com.app.lets_go_app.ui.components // или в отдельной папке

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.lets_go_app.model.IRepository
import com.app.lets_go_app.ui.expanded_event.ExpandedEventUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExpandedEventViewModel(
    private val repository: IRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpandedEventUiState())
    val uiState: StateFlow<ExpandedEventUiState> = _uiState.asStateFlow()

    fun loadEvent(eventId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val event = repository.getEventById(eventId)
            if (event == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            val isFavorite = repository.isFavoriteEvent(eventId)

            _uiState.update { currentState ->
                currentState.copy(
                    event = event,
                    isFavorite = isFavorite,
                    isLoading = false
                )
            }
        }
    }

    fun onFavoriteToggled(eventId: Int) {
        val isFavorite = repository.isFavoriteEvent(eventId)
        viewModelScope.launch {
            if (repository.setFavoriteEvent(eventId, !isFavorite)) {
                _uiState.update { currentState ->
                    currentState.copy(isFavorite = !isFavorite)
                }
            }
        }
    }
}