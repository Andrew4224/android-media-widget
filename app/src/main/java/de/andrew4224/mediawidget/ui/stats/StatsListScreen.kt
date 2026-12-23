package de.andrew4224.mediawidget.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.stats.Ranked
import de.andrew4224.mediawidget.ui.common.AppTheme
import de.andrew4224.mediawidget.ui.common.PageHeader
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.pageBackground
import de.andrew4224.mediawidget.ui.common.typography
import java.util.concurrent.TimeUnit

/** All most played artists or titles of the period chosen on the statistics page, with a search. */
@Composable
fun StatsListScreen(state: StatsUiState, kind: TopListKind, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val entries = kind.entries(state)
    val matches = remember(entries, query) {
        entries.withIndex().filter { (_, entry) ->
            query.isBlank() ||
                    entry.name.contains(query.trim(), ignoreCase = true) ||
                    entry.detail?.contains(query.trim(), ignoreCase = true) == true
        }
    }
    AppTheme {
        Scaffold(containerColor = pageBackground) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { PageHeader(stringResource(kind.title), onBack) }
                item {
                    Text(
                        periodTitle(state.period, state.start, state.offset),
                        style = typography.titleMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.stats_search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (matches.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.stats_search_none),
                            style = typography.bodySmall
                        )
                    }
                }
                items(matches, key = { it.index }) { (index, entry) -> RankedRow(index + 1, entry) }
            }
        }
    }
}

@Preview(name = "All titles", showBackground = true)
@Composable
private fun StatsListScreenPreview() {
    val minute = TimeUnit.MINUTES.toMillis(1)
    StatsListScreen(
        state = StatsUiState(
            titles = List(12) {
                Ranked(
                    "${stringResource(R.string.preview_song)} ${it + 1}",
                    stringResource(R.string.preview_artist),
                    (40 - it) * minute
                )
            },
        ),
        kind = TopListKind.TITLES,
        onBack = {},
    )
}
