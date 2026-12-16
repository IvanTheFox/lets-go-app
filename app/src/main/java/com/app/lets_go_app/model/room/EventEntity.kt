package com.app.lets_go_app.model.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.app.lets_go_app.model.Event
import com.app.lets_go_app.model.EventType
import kotlin.time.Instant

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val type: String,
    val price: Double,
    val datetime: Long,
    val timesFavorited: Int,
    val isFavorite: Boolean
)

fun EventEntity.toEvent() = Event(
    id = id,
    name = name,
    type = EventType.valueOf(type),
    price = price,
    datetime = Instant.fromEpochMilliseconds(datetime),
    timesFavorited = timesFavorited,
    isFavorite = isFavorite
)

fun Event.toEntity() = EventEntity(
    id = id,
    name = name,
    type = type.name,
    price = price,
    datetime = datetime.toEpochMilliseconds(),
    timesFavorited = timesFavorited,
    isFavorite = isFavorite
)
