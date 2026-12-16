package com.app.lets_go_app.ui.expanded_event

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.lets_go_app.LetsGoApp
import com.app.lets_go_app.ViewModelFactory
import com.app.lets_go_app.ui.components.ExpandedEventCard
import com.app.lets_go_app.ui.components.ExpandedEventViewModel

@Composable
fun ExpandedEventSection(
    eventId: Int,
    modifier: Modifier = Modifier
) {
    val diContainer = (LocalContext.current.applicationContext as LetsGoApp).container
    val viewModel: ExpandedEventViewModel = viewModel(factory = ViewModelFactory(diContainer))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(eventId) {
        viewModel.loadEvent(eventId)
    }

    when {
        uiState.isLoading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        uiState.event != null -> {
            ExpandedEventCard(
                event = uiState.event!!,
                isFavorite = uiState.isFavorite!!,
                onFavoriteClick = { viewModel.onFavoriteToggled(eventId) }
            )
        }
    }
}