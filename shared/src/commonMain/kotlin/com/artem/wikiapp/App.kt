package com.artem.wikiapp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.artem.wikiapp.config.WikiConfig
import com.artem.wikiapp.data.FavoritesStore
import com.artem.wikiapp.data.StoredWikiRepository
import com.artem.wikiapp.data.WikiRepository
import com.artem.wikiapp.data.WikiRepositoryImpl
import com.artem.wikiapp.data.remote.WikiApi
import com.artem.wikiapp.data.remote.wikiHttpClient
import com.artem.wikiapp.navigation.AppNavDisplay
import com.artem.wikiapp.navigation.WikiRoute
import com.artem.wikiapp.store.KeyValueStore
import com.artem.wikiapp.store.createKeyValueStore

private const val KEY_DARK_THEME = "dark_theme"

@Composable
fun App() {
    val store: KeyValueStore = remember { createKeyValueStore() }
    val favoritesStore = remember { FavoritesStore(store) }
    val localRepository = remember { StoredWikiRepository(store) }
    val repository: WikiRepository = remember {
        WikiRepositoryImpl(
            api = WikiApi(wikiHttpClient(WikiConfig.BASE_URL, WikiConfig.USER_AGENT)),
            favoritesStore = favoritesStore,
            localRepository = localRepository,
        )
    }
    val systemInDarkTheme = isSystemInDarkTheme()
    var isDarkTheme by remember {
        mutableStateOf(
            store.getString(KEY_DARK_THEME)?.toBooleanStrictOrNull() ?: systemInDarkTheme
        )
    }

    val onThemeToggle: () -> Unit = {
        val next = !isDarkTheme
        isDarkTheme = next
        store.putString(KEY_DARK_THEME, next.toString())
    }

    MaterialTheme(colorScheme = if (isDarkTheme) darkColorScheme() else lightColorScheme()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            val backStack = remember { mutableStateListOf<WikiRoute>(WikiRoute.List) }

            AppNavDisplay(
                backStack = backStack,
                repository = repository,
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
            )
        }
    }
}
