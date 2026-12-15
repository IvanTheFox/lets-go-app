package com.app.lets_go_app.ui.search_screen

import com.app.lets_go_app.model.Event
import com.app.lets_go_app.model.EventFilter
import com.app.lets_go_app.model.EventType
import com.app.lets_go_app.model.OrderType

data class SearchUiState(
    val query: String = "",
    val selectedTypes: Set<EventType> = emptySet(),
    val orderBy: OrderType = OrderType.POPULARITY,
    val isOrderDescending: Boolean = true,
    val events: List<Event> = emptyList(),
    val isLoading: Boolean = true,
    val isEndReached: Boolean = false,
    // Monotonically increasing counter that signals of a filter or sorting update
    val scrollResetToken: Int = 0
) {
    fun toFilter() = EventFilter(
        nameFilter = query.trim().ifEmpty { null },
        typeFilter = selectedTypes.ifEmpty { null },
        isOrderDescending = isOrderDescending,
        orderBy = orderBy
    )
}