package com.app.lets_go_app.ui.search_screen

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.lets_go_app.LetsGoApp
import com.app.lets_go_app.R
import com.app.lets_go_app.ViewModelFactory
import com.app.lets_go_app.model.EventType
import com.app.lets_go_app.model.OrderType
import com.app.lets_go_app.ui.components.EventCard

@StringRes
private fun OrderType.labelRes(): Int = when (this) {
    OrderType.POPULARITY -> R.string.order_popularity
    OrderType.DATETIME -> R.string.order_datetime
    OrderType.PRICE -> R.string.order_price
}

@Composable
fun SearchAppSection(
    modifier: Modifier = Modifier
) {
    val diContainer = (LocalContext.current.applicationContext as LetsGoApp).container
    val viewModel: SearchViewModel = viewModel(factory = ViewModelFactory(diContainer))

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    // Re-sync favorite marks changed on other screens (event card, Favorites tab)
    LaunchedEffect(Unit) { viewModel.refreshFavorites() }

    // Scroll to top only when the query/filters actually changed.
    // handledToken is saved across navigation
    var handledToken by rememberSaveable { mutableIntStateOf(uiState.scrollResetToken) }
    LaunchedEffect(uiState.scrollResetToken) {
        if (handledToken != uiState.scrollResetToken) {
            listState.scrollToItem(0)
            handledToken = uiState.scrollResetToken
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        OutlinedTextField(
            value = uiState.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = {
                Icon(painterResource(R.drawable.search), contentDescription = null)
            },
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(painterResource(R.drawable.close), stringResource(R.string.search_clear))
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                viewModel.onSearchSubmitted()
                focusManager.clearFocus()
            })
        )

        // Фильтр по типу события
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(EventType.entries) { type ->
                FilterChip(
                    selected = type in uiState.selectedTypes,
                    onClick = { viewModel.onTypeToggled(type) },
                    label = { Text(stringResource(type.typeNameId)) }
                )
            }
        }

        // Sorting
        LazyRow(
            modifier = Modifier.padding(top = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(OrderType.entries) { order ->
                val selected = uiState.orderBy == order
                val arrow = if (!selected) "" else if (uiState.isOrderDescending) " ↓" else " ↑"
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.onOrderSelected(order) },
                    label = { Text(stringResource(order.labelRes()) + arrow) }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (!uiState.isLoading && uiState.events.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_empty),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    items(uiState.events, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            onFavoriteClick = { viewModel.onFavoriteToggled(event.id) }
                        )
                    }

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
                            LaunchedEffect(Unit) { viewModel.loadMore() }
                        }
                    }
                }
            }
        }
    }
}