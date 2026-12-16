package com.app.lets_go_app.model.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [EventEntity::class], version = 1, exportSchema = false)
abstract class EventDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao

    companion object {
        fun create(context: Context): EventDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                EventDatabase::class.java,
                "events.db"
            ).build()
    }
}
