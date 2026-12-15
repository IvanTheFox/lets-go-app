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
                // Repo call error
                _uiState.update { it.copy(isLoading = false) }
            } else {
                // Successful repo call
                _uiState.update { it.copy(event = event, isLoading = false) }
            }
        }
    }

    fun onFavoriteToggled() {
        val event = _uiState.value.event ?: return
        val newValue = !event.isFavorite

        setFavoriteLocally(newValue) // the UI reacts immediately

        viewModelScope.launch {
            if (!repository.setFavoriteEvent(event.id, newValue)) {
                setFavoriteLocally(!newValue) // roll back on failure
            }
        }
    }

    private fun setFavoriteLocally(value: Boolean) {
        _uiState.update { state ->
            state.copy(event = state.event?.copy(isFavorite = value))
        }
    }
}