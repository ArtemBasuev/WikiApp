package com.artem.wikiapp.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.artem.wikiapp.platform.ExportResult
import com.artem.wikiapp.ui.ErrorBox
import com.artem.wikiapp.ui.LoadingBox
import org.jetbrains.compose.resources.stringResource
import wikiapp.shared.generated.resources.Res
import wikiapp.shared.generated.resources.back
import wikiapp.shared.generated.resources.export_dismiss
import wikiapp.shared.generated.resources.export_failed
import wikiapp.shared.generated.resources.export_favorites
import wikiapp.shared.generated.resources.export_handed
import wikiapp.shared.generated.resources.export_saved_to
import wikiapp.shared.generated.resources.favorites_title
import wikiapp.shared.generated.resources.no_favorites

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WikiFavoritesScreen(
    state: WikiFavoritesState,
    onIntent: (WikiFavoritesIntent) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backLabel = stringResource(Res.string.back)
    val contentState = state as? WikiFavoritesState.Content

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.favorites_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Text(
                            text = "←",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { contentDescription = backLabel }
                        )
                    }
                },
                actions = {
                    if (contentState != null && contentState.pages.isNotEmpty()) {
                        TextButton(onClick = { onIntent(WikiFavoritesIntent.ExportRequested) }) {
                            Text(stringResource(Res.string.export_favorites))
                        }
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (state) {
            WikiFavoritesState.Loading -> LoadingBox(contentModifier)

            WikiFavoritesState.Error -> ErrorBox(
                onRetry = { onIntent(WikiFavoritesIntent.RetryRequested) },
                modifier = contentModifier
            )

            WikiFavoritesState.Empty -> Box(contentModifier) {
                Text(
                    text = stringResource(Res.string.no_favorites),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is WikiFavoritesState.Content -> Column(modifier = contentModifier) {
                state.exportResult?.let { result ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (result) {
                                is ExportResult.SavedTo -> stringResource(Res.string.export_saved_to, result.path)
                                is ExportResult.Handed -> stringResource(Res.string.export_handed)
                                is ExportResult.Failed -> stringResource(Res.string.export_failed, result.reason)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onIntent(WikiFavoritesIntent.ExportMessageDismissed) }) {
                            Text(stringResource(Res.string.export_dismiss))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    items(items = state.pages, key = { it.pageid }) { page ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onIntent(WikiFavoritesIntent.PageClicked(page.pageid)) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = page.extract,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
