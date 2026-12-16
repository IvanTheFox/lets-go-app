package com.app.lets_go_app.ui.trending_screen

import com.app.lets_go_app.model.Event

data class TrendingUiState(
    val events: List<Event> = emptyList(),
    val favorites: List<Int> = emptyList(),
    val isLoading: Boolean = false,
    val isEndReached: Boolean = false
)