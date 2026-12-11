package com.app.lets_go_app.model

import com.app.lets_go_app.model.FakeRepository.Companion.DEFAULT_DELAY
import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.delay

class MockedRepository : IRepository {
    companion object {
        val localFavorites = listOf(2, 4, 7, 9, 11, 13, 16, 19, 21, 23, 26, 28, 31, 34, 36, 39, 41, 42, 45, 48, 50).toMutableList()
    }

    val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json()
        }
    }
    var url: String
        get() = "http://$field"

    init {
        // TODO: make a URL provider
        url = "127.0.0.1:3000"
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
        val response = client.get("$url/events/$id")
        if (response.status.isSuccess()) {
            return try {
                response.body()
            } catch (e: NoTransformationFoundException) {
                null
            }
        }
        return null
    }

    override suspend fun getTrendingEvents(count: Int): List<Event>? {
        val response = client.get("$url/events?sort=timesFavorited&order=desc&limit=$count")
        if (response.status.isSuccess()) {
            return try {
                response.body<List<Event>>()
            } catch (e: NoTransformationFoundException) {
                null
            }
        }
        return null
    }

    override suspend fun getTrendingEventsFrom(fromId: Int, count: Int): List<Event>? {
        val response = client.get("$url/events?sort=timesFavorited&order=desc")
        if (response.status.isSuccess()) {
            return try {
                selectEvents(response.body<List<Event>>(), fromId, count)
            } catch (e: NoTransformationFoundException) {
                null
            }
        }
        return null
    }

    override suspend fun getFavoriteEvents(count: Int): List<Event>? {
        val events = emptyList<Event>().toMutableList()
        for (i in 0..<count) {
            events.add(getEventById(localFavorites[i]) ?: return null)
        }
        return events
    }

    override suspend fun getFavoriteEventsFrom(fromId: Int, count: Int): List<Event>? {
        val events = emptyList<Event>().toMutableList()
        var i = localFavorites.indexOfFirst { it == fromId } + 1
        while (i < localFavorites.size && events.size < 10) {
            events.add(getEventById(localFavorites[i]) ?: return null)
            i += 1
        }
        return events
    }

    override suspend fun getFilteredEvents(filter: EventFilter, count: Int): List<Event>? {
        var request = "$url/events?"
        request += "sort=${filter.orderBy}"
        if (filter.isOrderDescending)
            request += "&order=desc"
        if (filter.nameFilter != null) {
            request += "&search=${filter.nameFilter}"
        }
        filter.typeFilter?.forEach {
            request += "&type=$it"
        }
        if (filter.fromPrice != null) {
            request += "&price_ge=${filter.fromPrice}"
        }
        if (filter.toPrice != null) {
            request += "&price_lte=${filter.toPrice}"
        }
        if (filter.fromDateTime != null) {
            request += "&datetime_gte=${filter.fromDateTime}"
        }
        if (filter.toDateTime != null) {
            request += "&datetime_lte=${filter.toDateTime}"
        }
        request += "&limit=$count"

        val response = client.get(request)
        if (response.status.isSuccess()) {
            return try {
                response.body()
            } catch (e: NoTransformationFoundException) {
                null
            }
        }

        return null
    }

    override suspend fun getFilteredEventsFrom(filter: EventFilter, fromId: Int, count: Int): List<Event>? {
        var request = "$url/events?"
        request += "sort=${filter.orderBy}"
        if (filter.isOrderDescending)
            request += "&order=desc"
        if (filter.nameFilter != null) {
            request += "&search=${filter.nameFilter}"
        }
        filter.typeFilter?.forEach {
            request += "&type=$it"
        }
        if (filter.fromPrice != null) {
            request += "&price_ge=${filter.fromPrice}"
        }
        if (filter.toPrice != null) {
            request += "&price_lte=${filter.toPrice}"
        }
        if (filter.fromDateTime != null) {
            request += "&datetime_gte=${filter.fromDateTime}"
        }
        if (filter.toDateTime != null) {
            request += "&datetime_lte=${filter.toDateTime}"
        }

        val response = client.get(request)
        if (response.status.isSuccess()) {
            return try {
                selectEvents(response.body(), fromId, count)
            } catch (e: NoTransformationFoundException) {
                null
            }
        }

        return null
    }

    override suspend fun isFavoriteEvent(id: Int): Boolean {
        return FakeRepository.localFavorites.contains(id)
    }

    override suspend fun setFavoriteEvent(eventId: Int, isFavorite: Boolean): Boolean {
        delay(DEFAULT_DELAY)
        if (isFavorite)
            if (!isFavoriteEvent(eventId))
                FakeRepository.localFavorites.add(eventId)
            else
                FakeRepository.localFavorites.remove(eventId)

        return true
    }

    override suspend fun updateFavoriteEvents(): Boolean {
        delay(DEFAULT_DELAY)
        return true
    }
}