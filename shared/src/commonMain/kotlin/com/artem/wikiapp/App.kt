package com.artem.wikiapp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import com.artem.wikiapp.config.WikiConfig
import com.artem.wikiapp.data.WikiRepository
import com.artem.wikiapp.data.WikiRepositoryImpl
import com.artem.wikiapp.data.remote.WikiApi
import com.artem.wikiapp.data.remote.wikiHttpClient
import com.artem.wikiapp.navigation.AppNavDisplay
import com.artem.wikiapp.navigation.WikiRoute

@Composable
fun App() {
    val repository: WikiRepository = remember {
        WikiRepositoryImpl(WikiApi(wikiHttpClient(WikiConfig.BASE_URL, WikiConfig.USER_AGENT)))
    }
    val systemInDarkTheme = isSystemInDarkTheme()
    var isDarkTheme by remember { mutableStateOf(systemInDarkTheme) }

    MaterialTheme(colorScheme = if (isDarkTheme) darkColorScheme() else lightColorScheme()) {
        val backStack = remember { mutableStateListOf<WikiRoute>(WikiRoute.List) }

        AppNavDisplay(
            backStack = backStack,
            repository = repository,
            isDarkTheme = isDarkTheme,
            onThemeToggle = { isDarkTheme = !isDarkTheme },
        )
    }
}