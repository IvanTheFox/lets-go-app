package com.app.lets_go_app

import android.content.Context
import com.app.lets_go_app.model.FakeRepository
import com.app.lets_go_app.model.IRepository
import com.app.lets_go_app.model.MockedRepository
import com.app.lets_go_app.model.url_providers.MockoonUrlProvider

class DependencyContainer(context: Context) {
    val urlProvider = MockoonUrlProvider(context)
    val repository: IRepository = MockedRepository(urlProvider)

//    val repository: IRepository = FakeRepository()
}