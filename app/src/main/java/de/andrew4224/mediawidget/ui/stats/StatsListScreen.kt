package de.andrew4224.mediawidget.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.stats.Ranked
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.ui.common.AppCard
import de.andrew4224.mediawidget.ui.common.AppTheme
import de.andrew4224.mediawidget.ui.common.PAGE_PADDING
import de.andrew4224.mediawidget.ui.common.PageHeader
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.pageBackground
import de.andrew4224.mediawidget.ui.common.typography
import java.util.concurrent.TimeUnit

/**
 * All most played artists or titles of the period chosen on the statistics page: totals, the top
 * three on a podium and the rest as a list, with a search.
 */
@Composable
fun StatsListScreen(
    state: StatsUiState,
    kind: TopListKind,
    onBack: () -> Unit,
    onPeriodChange: (StatsPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val entries = kind.entries(state)
    val matches = remember(entries, query) {
        entries.withIndex().filter { (_, entry) ->
            query.isBlank() ||
                    entry.name.contains(query.trim(), ignoreCase = true) ||
                    entry.detail?.contains(query.trim(), ignoreCase = true) == true
        }
    }
    val showPodium = query.isBlank() && entries.size >= PODIUM_SIZE
    val listed = if (showPodium) matches.drop(PODIUM_SIZE) else matches
    val maxMillis = entries.firstOrNull()?.millis
    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBackground),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = PAGE_PADDING, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { PageHeader(stringResource(kind.title), onBack) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PeriodPicker(state, onPeriodChange, onPrevious, onNext)
                    }
                }
                item { Summary(entries) }
                item {
                    Spacer(Modifier.height(4.dp))
                    SearchField(query) { query = it }
                }
                if (showPodium) item { Podium(entries.take(PODIUM_SIZE), kind.isTitles) }
                if (matches.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.stats_search_none),
                            style = typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                        )
                    }
                }
                items(listed, key = { it.index }) { (index, entry) ->
                    AppCard(modifier = Modifier.animateItem()) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                            RankedRow(index + 1, entry, kind.isTitles, maxMillis = maxMillis)
                        }
                    }
                }
            }
        }
    }
}

private const val PODIUM_SIZE = 3

/** How many entries there are and how long they played in total. */
@Composable
private fun Summary(entries: List<Ranked>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryTile(
                label = stringResource(R.string.stats_list_entries),
                value = pluralStringResource(
                    R.plurals.stats_list_count,
                    entries.size,
                    entries.size
                ),
                modifier = Modifier.weight(1f),
            )
            SummaryTile(
                label = stringResource(R.string.stats_listened),
                value = formatDuration(entries.sumOf { it.millis }),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier) {
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = typography.labelMedium, color = colorScheme.onSurfaceVariant)
            Text(
                value,
                style = typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.stats_search)) },
        leadingIcon = {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.stats_search_clear),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = colorScheme.surfaceContainer,
            focusedContainerColor = colorScheme.surfaceContainer,
            unfocusedBorderColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Second, first and third side by side, the first on the highest step. */
@Composable
private fun Podium(top: List<Ranked>, isTitles: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val steps = listOf(
            Step(
                top[1],
                2,
                72.dp,
                colorScheme.secondaryContainer,
                colorScheme.onSecondaryContainer
            ),
            Step(top[0], 1, 104.dp, colorScheme.primary, colorScheme.onPrimary),
            Step(top[2], 3, 52.dp, colorScheme.tertiaryContainer, colorScheme.onTertiaryContainer),
        )
        steps.forEach { step ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Avatar(step.entry.name, isTitles, size = if (step.rank == 1) 64.dp else 52.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    step.entry.name,
                    style = typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    formatDuration(step.entry.millis),
                    style = typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(step.height)
                        .clip(
                            RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = 6.dp,
                                bottomEnd = 6.dp
                            )
                        )
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    step.container,
                                    step.container.copy(alpha = 0.6f)
                                )
                            ),
                        ),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Text(
                        step.rank.toString(),
                        style = if (step.rank == 1) typography.headlineMedium else typography.titleLarge,
                        color = step.content,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

private data class Step(
    val entry: Ranked,
    val rank: Int,
    val height: Dp,
    val container: Color,
    val content: Color,
)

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
        onPeriodChange = {},
        onPrevious = {},
        onNext = {},
    )
}
