package com.app.lets_go_app.model.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface EventDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(events: List<EventEntity>)

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Int): EventEntity?

    @Query(
        """
        SELECT * FROM events
        WHERE type IN (:types)
          AND (:fromPrice IS NULL OR price >= :fromPrice)
          AND (:toPrice IS NULL OR price <= :toPrice)
          AND (:fromDateTime IS NULL OR datetime >= :fromDateTime)
          AND (:toDateTime IS NULL OR datetime <= :toDateTime)
        ORDER BY
          CASE WHEN :orderBy = 'timesFavorited' AND :descending THEN timesFavorited END DESC,
          CASE WHEN :orderBy = 'timesFavorited' AND NOT :descending THEN timesFavorited END ASC,
          CASE WHEN :orderBy = 'datetime' AND :descending THEN datetime END DESC,
          CASE WHEN :orderBy = 'datetime' AND NOT :descending THEN datetime END ASC,
          CASE WHEN :orderBy = 'price' AND :descending THEN price END DESC,
          CASE WHEN :orderBy = 'price' AND NOT :descending THEN price END ASC,
          id ASC
        """
    )
    suspend fun getEvents(
        types: List<String>,
        fromPrice: Double?,
        toPrice: Double?,
        fromDateTime: Long?,
        toDateTime: Long?,
        orderBy: String,
        descending: Boolean
    ): List<EventEntity>

    @Query("SELECT isFavorite FROM events WHERE id = :id")
    suspend fun isFavorite(id: Int): Boolean?

    @Query("UPDATE events SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Int, isFavorite: Boolean): Int
}
