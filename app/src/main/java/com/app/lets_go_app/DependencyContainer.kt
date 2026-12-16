package com.app.lets_go_app

import android.content.Context
import com.app.lets_go_app.model.IRepository
import com.app.lets_go_app.model.RoomRepository
import com.app.lets_go_app.model.room.EventDatabase
import com.app.lets_go_app.model.room.InitialEvents
import com.app.lets_go_app.model.url_providers.MockoonUrlProvider

class DependencyContainer(context: Context) {
    val urlProvider = MockoonUrlProvider(context)
    private val database = EventDatabase.create(context)
    val repository: IRepository = RoomRepository(
        database.eventDao(),
        InitialEvents(context.applicationContext)
    )

//    val repository: IRepository = MockedRepository(urlProvider)
//    val repository: IRepository = FakeRepository()
}