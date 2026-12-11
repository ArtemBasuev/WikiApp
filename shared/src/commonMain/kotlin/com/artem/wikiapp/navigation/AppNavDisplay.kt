package com.artem.wikiapp.navigation

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.artem.wikiapp.data.WikiRepository
import com.artem.wikiapp.detail.*
import com.artem.wikiapp.favorites.*
import com.artem.wikiapp.list.*
import com.artem.wikiapp.ui.SimpleViewModelFactory
import org.jetbrains.compose.resources.stringResource
import wikiapp.shared.generated.resources.Res
import wikiapp.shared.generated.resources.detail_pane_empty

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun AppNavDisplay(
    backStack: SnapshotStateList<WikiRoute>,
    repository: WikiRepository,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
) {
    val listDetailStrategy = rememberListDetailSceneStrategy<WikiRoute>()

    val listViewModel: WikiListViewModel = viewModel(
        factory = SimpleViewModelFactory { WikiListViewModel(repository) }
    )
    val listState by listViewModel.state.collectAsState()

    LaunchedEffect(listViewModel) {
        listViewModel.effects.collect { effect ->
            when (effect) {
                is WikiListEffect.NavigateToDetail -> backStack.add(WikiRoute.Detail(effect.pageId))
            }
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        sceneStrategies = listOf(listDetailStrategy),
        transitionSpec = {
            slideInHorizontally(initialOffsetX = { it }) togetherWith
                    slideOutHorizontally(targetOffsetX = { -it })
        },
        popTransitionSpec = {
            slideInHorizontally(initialOffsetX = { -it }) togetherWith
                    slideOutHorizontally(targetOffsetX = { it })
        },
        entryProvider = entryProvider {
            entry<WikiRoute.List>(
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(Res.string.detail_pane_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                )
            ) {
                WikiListScreen(
                    state = listState,
                    onIntent = listViewModel::onIntent,
                    onFavoritesClick = { backStack.add(WikiRoute.Favorites) },
                    isDarkTheme = isDarkTheme,
                    onThemeToggle = onThemeToggle,
                )
            }

            entry<WikiRoute.Detail>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
                val viewModel: WikiDetailViewModel = viewModel(
                    key = "detail-${route.pageId}",
                    factory = SimpleViewModelFactory { WikiDetailViewModel(route.pageId, repository) }
                )
                val state by viewModel.state.collectAsState()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is WikiDetailEffect.NavigateToDetail ->
                                backStack.add(WikiRoute.Detail(effect.pageId))
                        }
                    }
                }

                WikiDetailScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                    onBackClick = { backStack.removeLastOrNull() },
                )
            }

            entry<WikiRoute.Favorites> {
                val viewModel: WikiFavoritesViewModel = viewModel(
                    factory = SimpleViewModelFactory { WikiFavoritesViewModel(repository) }
                )
                val state by viewModel.state.collectAsState()

                LaunchedEffect(viewModel) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            is WikiFavoritesEffect.NavigateToDetail ->
                                backStack.add(WikiRoute.Detail(effect.pageId))
                        }
                    }
                }

                WikiFavoritesScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                    onBackClick = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}