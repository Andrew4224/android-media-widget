package de.andrew4224.mediawidget.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.stats.Ranked
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.ui.common.ChoicePills
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.TogglePill
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@Composable
fun StatsScreen(
    state: StatsUiState,
    onPeriodChange: (StatsPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowAll: (TopListKind) -> Unit,
) {
    var selectedBar by remember(state.period, state.start) { mutableStateOf<Int?>(null) }
    SubPage(
        stringResource(R.string.stats_title),
        actions = {
            FilledTonalIconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.stats_settings_title),
                )
            }
        },
    ) {
        ListeningCard(
            state,
            selectedBar,
            onSelectBar = { selectedBar = if (it == selectedBar) null else it },
            onPeriodChange = onPeriodChange,
            onPrevious = onPrevious,
            onNext = onNext,
            onOpenSettings = onOpenSettings,
        )
        if (state.totalMillis > 0 && state.hours.isNotEmpty()) ListeningTimes(state)
        if (state.artists.isNotEmpty() || state.titles.isNotEmpty()) TopLists(state, onShowAll)
    }
}

@Composable
internal fun periodTitle(period: StatsPeriod, start: LocalDate, offset: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    val medium = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    return when (period) {
        StatsPeriod.DAY -> when (offset) {
            0 -> stringResource(R.string.stats_today)
            -1 -> stringResource(R.string.stats_yesterday)
            else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
                .format(start)
        }

        StatsPeriod.WEEK -> "${medium.format(start)} – ${medium.format(start.plusDays(6))}"
        StatsPeriod.MONTH -> DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(start)
        StatsPeriod.YEAR -> start.year.toString()
    }
}

@Composable
private fun ListeningTimes(state: StatsUiState) {
    val locale = LocalConfiguration.current.locales[0]
    val hasWeekdays = state.weekdays.any { it.second > 0 }
    var byWeekday by rememberSaveable { mutableStateOf(false) }
    var selected by remember(state.period, state.start, byWeekday) { mutableStateOf<Int?>(null) }
    Section(stringResource(R.string.stats_times_title)) {
        if (hasWeekdays) {
            TwoChoices(
                R.string.stats_time_of_day,
                R.string.stats_weekdays,
                second = byWeekday,
                onSelect = { byWeekday = it },
            )
        }
        val showWeekdays = byWeekday && hasWeekdays
        val values = if (showWeekdays) state.weekdays.map { it.second } else state.hours
        fun name(index: Int) = if (showWeekdays) {
            state.weekdays[index].first.getDisplayName(DateTextStyle.FULL, locale)
        } else {
            hourRange(index, locale)
        }

        val peak = values.indices.maxBy { values[it] }
        Text(
            selected?.let {
                stringResource(R.string.stats_bar_title, name(it), formatDuration(values[it]))
            } ?: stringResource(
                if (showWeekdays) R.string.stats_peak_weekday else R.string.stats_peak_hour,
                name(peak)
            ),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
        SimpleBarChart(
            values = values,
            labels = if (showWeekdays) {
                state.weekdays.map { it.first.getDisplayName(DateTextStyle.SHORT, locale) }
            } else {
                List(24) { if (it % 6 == 0) it.toString() else "" }
            },
            highlight = selected ?: peak,
            onSelect = { selected = if (it == selected) null else it },
        )
    }
}

/** Two options as pills; [second] tells whether the second one is selected. */
@Composable
private fun TwoChoices(first: Int, secondLabel: Int, second: Boolean, onSelect: (Boolean) -> Unit) =
    ChoicePills(listOf(false, true), second, onSelect) {
        stringResource(if (it) secondLabel else first)
    }

internal fun hourRange(hour: Int, locale: Locale): String {
    val format = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    return "${format.format(LocalTime.of(hour, 0))} – ${
        format.format(
            LocalTime.of(
                (hour + 1) % 24,
                0
            )
        )
    }"
}

/** What a bar of the main chart stands for: an hour, a day or a month. */
@Composable
internal fun barTitle(period: StatsPeriod, start: LocalDate, index: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (period) {
        StatsPeriod.DAY -> hourRange(index, locale)
        StatsPeriod.WEEK, StatsPeriod.MONTH ->
            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
                .format(start.plusDays(index.toLong()))

        StatsPeriod.YEAR -> DateTimeFormatter.ofPattern("LLLL yyyy", locale)
            .format(start.plusMonths(index.toLong()))
    }
}

@Composable
internal fun comparison(state: StatsUiState, previousMillis: Long): String {
    val reference = stringResource(
        if (state.offset == 0) {
            when (state.period) {
                StatsPeriod.DAY -> R.string.stats_reference_day_now
                StatsPeriod.WEEK -> R.string.stats_reference_week_now
                StatsPeriod.MONTH -> R.string.stats_reference_month_now
                StatsPeriod.YEAR -> R.string.stats_reference_year_now
            }
        } else {
            when (state.period) {
                StatsPeriod.DAY -> R.string.stats_reference_day
                StatsPeriod.WEEK -> R.string.stats_reference_week
                StatsPeriod.MONTH -> R.string.stats_reference_month
                StatsPeriod.YEAR -> R.string.stats_reference_year
            }
        },
    )
    val difference = state.totalMillis - previousMillis
    return when {
        abs(difference) < TimeUnit.MINUTES.toMillis(1) ->
            stringResource(R.string.stats_compare_same, reference)

        difference > 0 -> stringResource(
            R.string.stats_compare_more,
            formatDuration(difference),
            reference
        )

        else -> stringResource(R.string.stats_compare_less, formatDuration(-difference), reference)
    }
}

/** Reports which of [count] equally wide bars was tapped. */
@Composable
internal fun Modifier.barTaps(count: Int, onSelect: (Int) -> Unit): Modifier {
    val currentOnSelect by rememberUpdatedState(onSelect)
    return pointerInput(count) {
        detectTapGestures { offset ->
            if (count > 0) currentOnSelect(
                (offset.x / size.width * count).toInt().coerceIn(0, count - 1)
            )
        }
    }
}

internal const val UNSELECTED_ALPHA = 0.35f

/** Single-colored bars; [highlight] is drawn stronger than the rest. */
@Composable
private fun SimpleBarChart(
    values: List<Long>,
    labels: List<String>,
    highlight: Int,
    onSelect: (Int) -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = typography.labelSmall.copy(color = colorScheme.onSurfaceVariant)
    val axisColor = colorScheme.outlineVariant
    val strong = colorScheme.primary
    val weak = strong.copy(alpha = UNSELECTED_ALPHA)
    val max = values.maxOrNull() ?: 0L
    if (max > 0) Text(formatDuration(max), style = labelStyle)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .barTaps(values.size, onSelect),
    ) {
        val labelHeight = 18.dp.toPx()
        val chartHeight = size.height - labelHeight
        val slot = size.width / values.size.coerceAtLeast(1)
        val barWidth = slot * 0.7f
        drawLine(axisColor, Offset(0f, chartHeight), Offset(size.width, chartHeight))
        values.forEachIndexed { index, value ->
            val x = index * slot + (slot - barWidth) / 2
            if (max > 0 && value > 0) {
                val height = value.toFloat() / max * chartHeight
                drawRect(
                    if (index == highlight) strong else weak,
                    Offset(x, chartHeight - height),
                    Size(barWidth, height),
                )
            }
            val label = labels[index]
            if (label.isNotEmpty()) {
                val layout = measurer.measure(label, labelStyle)
                val left = (x + barWidth / 2 - layout.size.width / 2)
                    .coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
                drawText(layout, topLeft = Offset(left, chartHeight + 2.dp.toPx()))
            }
        }
    }
}

/** Most played artists or titles, optionally only the new ones, with a page for the full list. */
@Composable
private fun TopLists(state: StatsUiState, onShowAll: (TopListKind) -> Unit) {
    var showTitles by rememberSaveable { mutableStateOf(false) }
    var onlyNew by rememberSaveable { mutableStateOf(false) }
    val hasNew = state.newArtists.isNotEmpty() || state.newTitles.isNotEmpty()
    val kind = when {
        onlyNew && hasNew && showTitles -> TopListKind.NEW_TITLES
        onlyNew && hasNew -> TopListKind.NEW_ARTISTS
        showTitles -> TopListKind.TITLES
        else -> TopListKind.ARTISTS
    }
    val entries = kind.entries(state)
    Section(stringResource(R.string.stats_top_title)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                TwoChoices(
                    R.string.stats_artists,
                    R.string.stats_titles,
                    second = showTitles,
                    onSelect = { showTitles = it },
                )
            }
            if (hasNew) {
                TogglePill(stringResource(R.string.stats_only_new), onlyNew) { onlyNew = it }
            }
        }
        val top = entries.firstOrNull()
        if (top == null) {
            Text(stringResource(R.string.stats_no_data), style = typography.bodySmall)
        } else {
            TopEntry(top, kind.isTitles)
            entries.drop(1).take(TOP_COUNT - 1).forEachIndexed { index, entry ->
                RankedRow(index + 2, entry, kind.isTitles, maxMillis = top.millis)
            }
        }
        if (entries.size > TOP_COUNT) {
            TextButton(onClick = { onShowAll(kind) }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.stats_show_all, entries.size))
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            stringResource(kind.hint),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

/** Number one, larger and on a colored card. */
@Composable
private fun TopEntry(entry: Ranked, isTitle: Boolean) {
    val container = colorScheme.primaryContainer
    val content = colorScheme.onPrimaryContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(
                Brush.horizontalGradient(listOf(container, container.copy(alpha = 0.55f))),
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(entry.name, isTitle, size = 56.dp)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.stats_number_one),
                style = typography.labelMedium,
                color = content.copy(alpha = 0.75f),
            )
            Text(
                entry.name,
                style = typography.titleLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.detail != null) {
                Text(
                    entry.detail,
                    style = typography.bodyMedium,
                    color = content.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(formatDuration(entry.millis), style = typography.titleMedium, color = content)
    }
}

private const val TOP_COUNT = 5

/** The lists of most played and of new artists and titles; each has a page with the full list. */
enum class TopListKind {
    ARTISTS, TITLES, NEW_ARTISTS, NEW_TITLES;

    val title: Int
        get() = when (this) {
            ARTISTS -> R.string.stats_top_artists
            TITLES -> R.string.stats_top_titles
            NEW_ARTISTS -> R.string.stats_new_artists
            NEW_TITLES -> R.string.stats_new_titles
        }

    val isTitles: Boolean get() = this == TITLES || this == NEW_TITLES

    val hint: Int
        get() = if (this == ARTISTS || this == TITLES) R.string.stats_top_hint else R.string.stats_new_hint

    fun entries(state: StatsUiState): List<Ranked> = when (this) {
        ARTISTS -> state.artists
        TITLES -> state.titles
        NEW_ARTISTS -> state.newArtists
        NEW_TITLES -> state.newTitles
    }
}

/** A place of a top list; with [maxMillis] a bar shows how it compares to number one. */
@Composable
internal fun RankedRow(rank: Int, entry: Ranked, isTitle: Boolean, maxMillis: Long? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            rank.toString(),
            style = typography.labelLarge,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp),
        )
        Spacer(Modifier.width(4.dp))
        Avatar(entry.name, isTitle, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                entry.name,
                style = typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.detail != null) {
                Text(
                    entry.detail,
                    style = typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (maxMillis != null && maxMillis > 0) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (entry.millis.toFloat() / maxMillis).coerceIn(0f, 1f) },
                    color = colorScheme.primary,
                    trackColor = colorScheme.surfaceContainerHighest,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            formatDuration(entry.millis),
            style = typography.labelLarge,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

/** The initial of an artist, or a note for a title, on a color picked from the name. */
@Composable
internal fun Avatar(name: String, isTitle: Boolean, size: Dp) {
    val colors = listOf(
        colorScheme.primaryContainer to colorScheme.onPrimaryContainer,
        colorScheme.secondaryContainer to colorScheme.onSecondaryContainer,
        colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer,
    )
    val (container, content) = colors[Math.floorMod(name.hashCode(), colors.size)]
    Box(
        modifier = Modifier
            .size(size)
            .clip(if (isTitle) MaterialTheme.shapes.small else CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        container,
                        content.copy(alpha = 0.25f).compositeOver(container)
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isTitle) {
            Icon(
                painter = painterResource(R.drawable.ic_music_note),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(size / 2),
            )
        } else {
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "?",
                style = if (size > 48.dp) typography.headlineSmall else typography.titleMedium,
                color = content,
            )
        }
    }
}

@Composable
internal fun formatDuration(millis: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis)
    return when {
        minutes >= 60 -> stringResource(R.string.stats_hours_minutes, minutes / 60, minutes % 60)
        minutes >= 1 -> stringResource(R.string.stats_minutes, minutes)
        else -> stringResource(
            R.string.settings_seconds,
            TimeUnit.MILLISECONDS.toSeconds(millis).toInt()
        )
    }
}

@Preview(name = "Statistics", showBackground = true)
@Composable
private fun StatsScreenPreview() {
    val hour = TimeUnit.HOURS.toMillis(1)
    StatsScreen(
        state = StatsUiState(
            mode = StatsMode.FAVORITES,
            period = StatsPeriod.WEEK,
            offset = -1,
            bars = List(7) { mapOf(SPOTIFY_PACKAGE to hour * (it % 3 + 1), "other" to hour / 2) },
            apps = listOf(
                AppShare(SPOTIFY_PACKAGE, "Spotify", 0xFF1DB954.toInt(), 14 * hour),
                AppShare("other", "Podcasts", 0xFF8E24AA.toInt(), 7 * hour / 2),
            ),
            totalMillis = 35 * hour / 2,
            artists = listOf(Ranked(stringResource(R.string.preview_artist), null, 3 * hour)),
            titles = listOf(
                Ranked(
                    stringResource(R.string.preview_song),
                    stringResource(R.string.preview_artist),
                    hour
                ),
            ),
            hours = List(24) { hour * (it % 8) / 4 },
            hasData = true,
            canGoBack = true,
        ),
        onPeriodChange = {},
        onPrevious = {},
        onNext = {},
        onOpenSettings = {},
        onShowAll = {},
    )
}
