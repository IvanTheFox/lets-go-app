package com.app.lets_go_app.model

import com.app.lets_go_app.model.room.EventDao
import com.app.lets_go_app.model.room.InitialEvents
import com.app.lets_go_app.model.room.toEvent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

class RoomRepository(
    private val dao: EventDao,
    private val initialEvents: InitialEvents
) : IRepository {
    private val favoriteIds = ConcurrentHashMap.newKeySet<Int>()

    private val initMutex = Mutex()

    @Volatile
    private var isReady = false

    private suspend fun initIfNeeded() {
        if (isReady) return
        initMutex.withLock {
            if (isReady) return
            dao.insertAll(initialEvents.load())
            favoriteIds.addAll(dao.getFavoriteIds())
            isReady = true
        }
    }

    private suspend fun query(filter: EventFilter): List<Event> {
        initIfNeeded()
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
        initIfNeeded()
        return dao.getById(id)?.toEvent()
    }

    override suspend fun getTrendingEvents(count: Int): List<Event> =
        query(EventFilter()).take(count)

    override suspend fun getTrendingEventsFrom(fromId: Int, count: Int): List<Event> =
        query(EventFilter()).after(fromId).take(count)

    override suspend fun getFavoriteEvents(count: Int): List<Event> =
        query(EventFilter()).filter { it.id in favoriteIds }.take(count)

    override suspend fun getFavoriteEventsFrom(fromId: Int, count: Int): List<Event> =
        query(EventFilter()).after(fromId).filter { it.id in favoriteIds }.take(count)

    override suspend fun getFilteredEvents(filter: EventFilter, count: Int): List<Event> =
        query(filter).take(count)

    override suspend fun getFilteredEventsFrom(filter: EventFilter, fromId: Int, count: Int): List<Event> =
        query(filter).after(fromId).take(count)

    override fun isFavoriteEvent(id: Int): Boolean = id in favoriteIds

    override fun selectFavoriteEvents(ids: List<Int>): List<Int> =
        ids.filter { it in favoriteIds }

    override suspend fun setFavoriteEvent(eventId: Int, isFavorite: Boolean): Boolean {
        initIfNeeded()
        if (dao.setFavorite(eventId, isFavorite) == 0 && dao.getById(eventId) == null) return false

        if (isFavorite) favoriteIds.add(eventId) else favoriteIds.remove(eventId)
        return true
    }
}