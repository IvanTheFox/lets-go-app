package com.app.lets_go_app.model.url_providers

interface IUrlProvider {
    suspend fun awaitUrl(): String?
}