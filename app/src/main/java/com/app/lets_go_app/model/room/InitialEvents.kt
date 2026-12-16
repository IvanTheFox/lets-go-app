package com.app.lets_go_app.model.room

import android.content.Context
import com.app.lets_go_app.model.EventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

class InitialEvents(private val context: Context) {
    @Serializable
    private data class Item(
        val id: Int,
        val name: String,
        val type: EventType,
        val price: Double,
        val datetime: Instant,
        val timesFavorited: Int,
        val isFavorite: Boolean = false
    )

    suspend fun load(): List<EventEntity> = withContext(Dispatchers.IO) {
        val text = context.assets.open("events.json").bufferedReader().use { it.readText() }
        Json.decodeFromString<List<Item>>(text).map {
            EventEntity(
                id = it.id,
                name = it.name,
                type = it.type.name,
                price = it.price,
                datetime = it.datetime.toEpochMilliseconds(),
                timesFavorited = it.timesFavorited,
                isFavorite = it.isFavorite
            )
        }
    }
}
