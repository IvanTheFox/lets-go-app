package com.app.lets_go_app.ui.trending_screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.lets_go_app.LetsGoApp
import com.app.lets_go_app.ViewModelFactory
import com.app.lets_go_app.ui.components.EventCard

@Composable
fun TrendingAppSection(
    modifier: Modifier = Modifier
) {
    val diContainer = (LocalContext.current.applicationContext as LetsGoApp).container
    val viewModel: TrendingViewModel = viewModel(factory = ViewModelFactory(diContainer))

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshFavorites() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        items(uiState.events, key = { it.id }) { event ->
            EventCard(
                event = event,
                isFavorite = uiState.favorites.contains(event.id),
                onFavoriteClick = { viewModel.onFavoriteToggled(event.id) }
            )
        }

        // Screen footer
        item {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (!uiState.isEndReached) {
                LaunchedEffect(Unit) { viewModel.loadMoreTrendingEvents() }
            }
        }
    }
}