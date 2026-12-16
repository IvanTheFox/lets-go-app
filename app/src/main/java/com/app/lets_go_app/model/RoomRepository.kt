package com.app.lets_go_app.model

import com.app.lets_go_app.model.room.EventDao
import com.app.lets_go_app.model.room.toEntity
import com.app.lets_go_app.model.room.toEvent

class RoomRepository(private val dao: EventDao) : IRepository {
    @Volatile
    private var isSeeded = false

    private suspend fun seedIfNeeded() {
        if (isSeeded) return
        dao.insertAll(
            FakeRepository.eventDataBase.map {
                it.copy(isFavorite = it.id in FakeRepository.localFavorites).toEntity()
            }
        )
        isSeeded = true
    }

    private suspend fun query(filter: EventFilter): List<Event> {
        seedIfNeeded()
        val events = dao.getEvents(
            types = (filter.typeFilter ?: EventType.entries).map { it.name },
            fromPrice = filter.fromPrice,
            toPrice = filter.toPrice,
            fromDateTime = filter.fromDateTime?.toEpochMilliseconds(),
            toDateTime = filter.toDateTime?.toEpochMilliseconds(),
            orderBy = filter.orderBy.typeName,
            descending = filter.isOrderDescending
        ).map { it.toEvent() }

        val name = filter.nameFilter ?: return events
        return events.filter { it.name.contains(name, ignoreCase = true) }
    }

    private fun List<Event>.after(fromId: Int): List<Event> =
        drop(indexOfFirst { it.id == fromId } + 1)

    override suspend fun getEventById(id: Int): Event? {
        seedIfNeeded()
        return dao.getById(id)?.toEvent()
    }

    override suspend fun getTrendingEvents(count: Int): List<Event> =
        query(EventFilter()).take(count)

    override suspend fun getTrendingEventsFrom(fromId: Int, count: Int): List<Event> =
        query(EventFilter()).after(fromId).take(count)

    override suspend fun getFavoriteEvents(count: Int): List<Event> =
        query(EventFilter()).filter { it.isFavorite }.take(count)

    override suspend fun getFavoriteEventsFrom(fromId: Int, count: Int): List<Event> =
        query(EventFilter()).after(fromId).filter { it.isFavorite }.take(count)

    override suspend fun getFilteredEvents(filter: EventFilter, count: Int): List<Event> =
        query(filter).take(count)

    override suspend fun getFilteredEventsFrom(filter: EventFilter, fromId: Int, count: Int): List<Event> =
        query(filter).after(fromId).take(count)

    override suspend fun isFavoriteEvent(id: Int): Boolean? {
        seedIfNeeded()
        return dao.isFavorite(id)
    }

    override suspend fun setFavoriteEvent(eventId: Int, isFavorite: Boolean): Boolean {
        seedIfNeeded()
        return dao.setFavorite(eventId, isFavorite) > 0
    }

    override suspend fun updateFavoriteEvents(): Boolean = true
}
