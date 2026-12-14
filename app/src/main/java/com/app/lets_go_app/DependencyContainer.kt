package com.app.lets_go_app

import com.app.lets_go_app.model.FakeRepository
import com.app.lets_go_app.model.IRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DependencyContainer {
    val repository: IRepository = FakeRepository()
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}