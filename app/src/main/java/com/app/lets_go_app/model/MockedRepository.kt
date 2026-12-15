package com.app.lets_go_app.model

import com.app.lets_go_app.model.url_providers.IUrlProvider
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class MockedRepository(private val urlProvider: IUrlProvider,) : IRepository {
    companion object {
        val localFavorites = listOf(2, 4, 7, 9, 11, 13, 16, 19, 21, 23, 26, 28, 31, 34, 36, 39, 41, 42, 45, 48, 50).toMutableList()
        val DEFAULT_DELAY = 500.milliseconds
    }

    val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json()
        }
    }

    private fun applyFavorite(events: List<Event>) {
        events.forEach {
            if (localFavorites.contains(it.id))
                it.isFavorite = true
        }
    }

    private suspend fun getUrl(): String? {
        val rawUrl = urlProvider.awaitUrl() ?: return null
        if (rawUrl.isBlank() || rawUrl == "null") return null
        return if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "http://$rawUrl"
        }
    }

    fun selectEvents(events: List<Event>, fromId: Int, count: Int): List<Event> {
        val selectedEvents = emptyList<Event>().toMutableList()
        var i = events.indexOfFirst { it.id == fromId } + 1
        while (i < events.size && selectedEvents.size < 10) {
            selectedEvents.add(events[i])
            i += 1
        }

        return selectedEvents
    }

    override suspend fun getEventById(id: Int): Event? {
        val baseUrl = getUrl() ?: return null
        return try {
            val response = client.get("$baseUrl/events/$id")
            if (response.status.isSuccess()) {
                response.body()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun getTrendingEvents(count: Int): List<Event>? {
        val baseUrl = getUrl() ?: return null
        return try {
            val response = client.get("$baseUrl/events") {
                parameter("sort", "timesFavorited")
                parameter("order", "desc")
                parameter("limit", count)
            }
            if (response.status.isSuccess()) {
                val events = response.body<List<Event>>()
                applyFavorite(events)
                events
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun getTrendingEventsFrom(fromId: Int, count: Int): List<Event>? {
        val baseUrl = getUrl() ?: return null
        return try {
            val response = client.get("$baseUrl/events") {
                parameter("sort", "timesFavorited")
                parameter("order", "desc")
            }
            if (response.status.isSuccess()) {
                val events = selectEvents(response.body<List<Event>>(), fromId, count)
                applyFavorite(events)
                events
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun getFavoriteEvents(count: Int): List<Event>? {
        val events = emptyList<Event>().toMutableList()
        for (i in 0..<count) {
            events.add(getEventById(localFavorites[i]) ?: return null)
        }
        applyFavorite(events)
        return events
    }

    override suspend fun getFavoriteEventsFrom(fromId: Int, count: Int): List<Event>? {
        val events = emptyList<Event>().toMutableList()
        var i = localFavorites.indexOfFirst { it == fromId } + 1
        while (i < localFavorites.size && events.size < 10) {
            events.add(getEventById(localFavorites[i]) ?: return null)
            i += 1
        }
        applyFavorite(events)
        return events
    }

    override suspend fun getFilteredEvents(filter: EventFilter, count: Int): List<Event>? {
        val baseUrl = getUrl() ?: return null
        return try {
            val response = client.get("$baseUrl/events") {
                parameter("sort", filter.orderBy.typeName)
                if (filter.isOrderDescending)
                    parameter("order", "desc")
                if (filter.nameFilter != null) {
                    parameter("search", filter.nameFilter)
                }
                filter.typeFilter?.forEach {
                    parameter("type_eq", it)
                }
                if (filter.fromPrice != null) {
                    parameter("price_ge", filter.fromPrice)
                }
                if (filter.toPrice != null) {
                    parameter("price_lte", filter.toPrice)
                }
                if (filter.fromDateTime != null) {
                    parameter("datetime_gte", filter.fromDateTime)
                }
                if (filter.toDateTime != null) {
                    parameter("datetime_lte", filter.toDateTime)
                }
                parameter("limit", count)
            }
            if (response.status.isSuccess()) {
                val events = response.body<List<Event>>()
                applyFavorite(events)
                events
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun getFilteredEventsFrom(filter: EventFilter, fromId: Int, count: Int): List<Event>? {
        val baseUrl = getUrl() ?: return null
        return try {
            val response = client.get("$baseUrl/events") {
                parameter("sort", filter.orderBy.typeName)
                if (filter.isOrderDescending)
                    parameter("order", "desc")
                if (filter.nameFilter != null) {
                    parameter("search", filter.nameFilter)
                }
                filter.typeFilter?.forEach {
                    parameter("type_eq", it)
                }
                if (filter.fromPrice != null) {
                    parameter("price_ge", filter.fromPrice)
                }
                if (filter.toPrice != null) {
                    parameter("price_lte", filter.toPrice)
                }
                if (filter.fromDateTime != null) {
                    parameter("datetime_gte", filter.fromDateTime)
                }
                if (filter.toDateTime != null) {
                    parameter("datetime_lte", filter.toDateTime)
                }
            }
            if (response.status.isSuccess()) {
                val events = selectEvents(response.body(), fromId, count)
                applyFavorite(events)
                events
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun isFavoriteEvent(id: Int): Boolean {
        return localFavorites.contains(id)
    }

    override suspend fun setFavoriteEvent(eventId: Int, isFavorite: Boolean): Boolean {
        delay(DEFAULT_DELAY)
        if (isFavorite) {
            if (!isFavoriteEvent(eventId)) {
                localFavorites.add(eventId)
            }
        }
        else {
            localFavorites.remove(eventId)
        }

        return true
    }

    override suspend fun updateFavoriteEvents(): Boolean {
        delay(DEFAULT_DELAY)
        return true
    }
}