package de.andrew4224.mediawidget.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.stats.Ranked
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.SwitchRow
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import java.time.format.TextStyle as DateTextStyle

@Composable
fun StatsScreen(
    state: StatsUiState,
    onBack: () -> Unit,
    onPeriodChange: (StatsPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onModeChange: (StatsMode) -> Unit,
    onRetentionChange: (Int) -> Unit,
    onBackupChange: (Boolean) -> Unit,
    onBackupMessageShown: () -> Unit,
    onClear: () -> Unit,
    onShowAll: (TopListKind) -> Unit,
) {
    SubPage(
        stringResource(R.string.stats_title),
        onBack,
        overlay = { BackupToast(state.backupMessage, onBackupMessageShown) },
    ) {
        Section(stringResource(R.string.stats_listening_title)) {
            PeriodChoice(state.period, onPeriodChange)
            PeriodNavigation(state, onPrevious, onNext)
            when {
                !state.hasData -> Text(
                    stringResource(
                        if (state.mode == StatsMode.OFF) R.string.stats_off_hint else R.string.stats_nothing_recorded,
                    ),
                    style = typography.bodySmall,
                )

                else -> {
                    Text(
                        stringResource(R.string.stats_total, formatDuration(state.totalMillis)),
                        style = typography.titleSmall,
                    )
                    StackedBarChart(state)
                    if (state.apps.isEmpty()) {
                        Text(stringResource(R.string.stats_no_data), style = typography.bodySmall)
                    }
                    state.apps.forEach { AppRow(it, state.totalMillis) }
                }
            }
        }
        RecordingSettings(state, onModeChange, onRetentionChange, onBackupChange, onClear)
        TopListKind.entries.forEach { kind ->
            val entries = kind.entries(state)
            if (entries.isNotEmpty()) TopList(kind, entries) { onShowAll(kind) }
        }
    }
}

@Composable
private fun PeriodChoice(selected: StatsPeriod, onSelect: (StatsPeriod) -> Unit) {
    val periods = StatsPeriod.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        periods.forEachIndexed { index, period ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onSelect(period) },
                shape = SegmentedButtonDefaults.itemShape(index, periods.size),
                icon = {},
            ) {
                Text(stringResource(period.label), maxLines = 1)
            }
        }
    }
}

private val StatsPeriod.label: Int
    get() = when (this) {
        StatsPeriod.DAY -> R.string.stats_period_day
        StatsPeriod.WEEK -> R.string.stats_period_week
        StatsPeriod.MONTH -> R.string.stats_period_month
        StatsPeriod.YEAR -> R.string.stats_period_year
    }

@Composable
private fun PeriodNavigation(state: StatsUiState, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = state.canGoBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.cd_previous_period),
            )
        }
        Text(
            periodTitle(state.period, state.start, state.offset),
            style = typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNext, enabled = state.canGoForward) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = stringResource(R.string.cd_next_period),
            )
        }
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

private fun barLabels(
    period: StatsPeriod,
    start: LocalDate,
    count: Int,
    locale: Locale
): List<String> =
    List(count) { index ->
        when (period) {
            StatsPeriod.DAY -> if (index % 6 == 0) index.toString() else ""
            StatsPeriod.WEEK -> start.plusDays(index.toLong()).dayOfWeek
                .getDisplayName(DateTextStyle.SHORT, locale)

            StatsPeriod.MONTH -> if (index % 7 == 0) (index + 1).toString() else ""
            StatsPeriod.YEAR -> start.plusMonths(index.toLong()).month
                .getDisplayName(DateTextStyle.NARROW, locale)
        }
    }

@Composable
private fun StackedBarChart(state: StatsUiState) {
    val measurer = rememberTextMeasurer()
    val labelStyle = typography.labelSmall.copy(color = colorScheme.onSurfaceVariant)
    val axisColor = colorScheme.outlineVariant
    val labels =
        barLabels(state.period, state.start, state.bars.size, LocalConfiguration.current.locales[0])
    val colors = state.apps.associate { it.packageName to Color(it.color) }
    val max = state.bars.maxOfOrNull { it.values.sum() } ?: 0L
    if (max > 0) {
        Text(formatDuration(max), style = labelStyle)
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
    ) {
        val labelHeight = 18.dp.toPx()
        val chartHeight = size.height - labelHeight
        val slot = size.width / state.bars.size.coerceAtLeast(1)
        val barWidth = slot * 0.7f
        drawLine(axisColor, Offset(0f, 0f), Offset(size.width, 0f))
        drawLine(axisColor, Offset(0f, chartHeight), Offset(size.width, chartHeight))
        state.bars.forEachIndexed { index, bar ->
            val x = index * slot + (slot - barWidth) / 2
            var top = chartHeight
            if (max > 0) {
                state.apps.forEach { app ->
                    val millis = bar[app.packageName] ?: return@forEach
                    val height = millis.toFloat() / max * chartHeight
                    top -= height
                    drawRect(
                        colors.getValue(app.packageName),
                        Offset(x, top),
                        Size(barWidth, height)
                    )
                }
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

@Composable
private fun AppRow(app: AppShare, totalMillis: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(app.color)),
        )
        Spacer(Modifier.width(12.dp))
        Text(app.label, modifier = Modifier.weight(1f))
        Text(
            stringResource(
                R.string.stats_share,
                formatDuration(app.millis),
                (app.millis * 100f / totalMillis.coerceAtLeast(1)).roundToInt(),
            ),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TopList(kind: TopListKind, entries: List<Ranked>, onShowAll: () -> Unit) {
    Section(stringResource(kind.title)) {
        entries.take(TOP_COUNT).forEachIndexed { index, entry -> RankedRow(index + 1, entry) }
        Text(stringResource(R.string.stats_top_hint), style = typography.bodySmall)
        if (entries.size > TOP_COUNT) {
            OutlinedButton(onClick = onShowAll) {
                Text(stringResource(R.string.stats_show_all, entries.size))
            }
        }
    }
}

private const val TOP_COUNT = 10

/** The two lists of most played artists and titles; both have a page with the full list. */
enum class TopListKind {
    ARTISTS, TITLES;

    val title: Int
        get() = if (this == ARTISTS) R.string.stats_top_artists else R.string.stats_top_titles

    fun entries(state: StatsUiState): List<Ranked> =
        if (this == ARTISTS) state.artists else state.titles
}

@Composable
internal fun RankedRow(rank: Int, entry: Ranked) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$rank.", modifier = Modifier.width(32.dp), color = colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(entry.name, maxLines = 1)
            if (entry.detail != null) {
                Text(
                    entry.detail,
                    style = typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            formatDuration(entry.millis),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecordingSettings(
    state: StatsUiState,
    onModeChange: (StatsMode) -> Unit,
    onRetentionChange: (Int) -> Unit,
    onBackupChange: (Boolean) -> Unit,
    onClear: () -> Unit,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var pendingBackup by rememberSaveable { mutableStateOf<Boolean?>(null) }
    Section(stringResource(R.string.stats_recording_title)) {
        Column {
            StatsMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = mode == state.mode,
                            role = Role.RadioButton,
                            onClick = { onModeChange(mode) },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = mode == state.mode, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(mode.label))
                }
            }
        }
        Text(stringResource(R.string.stats_recording_text), style = typography.bodySmall)
        Text(stringResource(R.string.stats_retention_title))
        RetentionChoice(state.retentionDays, onRetentionChange)
        SwitchRow(stringResource(R.string.stats_backup), state.backup) { pendingBackup = it }
        Text(stringResource(R.string.stats_backup_text), style = typography.bodySmall)
        OutlinedButton(onClick = { confirmClear = true }) {
            Text(stringResource(R.string.stats_delete))
        }
    }
    pendingBackup?.let { enable ->
        AlertDialog(
            onDismissRequest = { pendingBackup = null },
            title = {
                Text(stringResource(if (enable) R.string.stats_backup_on_title else R.string.stats_backup_off_title))
            },
            text = {
                Text(stringResource(if (enable) R.string.stats_backup_on_text else R.string.stats_backup_off_text))
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingBackup = null
                    onBackupChange(enable)
                }) {
                    Text(stringResource(if (enable) R.string.stats_backup_on_confirm else R.string.stats_backup_off_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBackup = null }) {
                    Text(stringResource(R.string.stats_cancel))
                }
            },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.stats_delete_confirm_title)) },
            text = { Text(stringResource(R.string.stats_delete_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClear()
                }) { Text(stringResource(R.string.stats_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.stats_cancel))
                }
            },
        )
    }
}

@Composable
private fun BoxScope.BackupToast(message: BackupMessage?, onShown: () -> Unit) {
    var shown by remember { mutableStateOf<BackupMessage?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        shown = message
        visible = true
        delay(TOAST_DURATION_MS.milliseconds)
        visible = false
        onShown()
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it * 2 } + fadeIn(),
        exit = slideOutVertically { it * 2 } + fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(16.dp),
    ) {
        val failed = shown == BackupMessage.FAILED
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (failed) colorScheme.error else colorResource(R.color.toast_success),
            contentColor = if (failed) colorScheme.onError else Color.White,
            shadowElevation = 6.dp,
        ) {
            Text(
                stringResource(
                    when (shown) {
                        BackupMessage.INCLUDED -> R.string.stats_backup_done_on
                        BackupMessage.DEVICE_ONLY -> R.string.stats_backup_done_off
                        else -> R.string.stats_backup_failed
                    },
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

private const val TOAST_DURATION_MS = 3_000L

internal val StatsMode.label: Int
    get() = when (this) {
        StatsMode.OFF -> R.string.stats_mode_off
        StatsMode.FAVORITES -> R.string.stats_mode_favorites
        StatsMode.ENABLED -> R.string.stats_mode_enabled
        StatsMode.ALL -> R.string.stats_mode_all
    }

@Composable
private fun RetentionChoice(selected: Int, onSelect: (Int) -> Unit) {
    val options = AppSettings.STATS_RETENTIONS
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, days ->
            SegmentedButton(
                selected = days == selected,
                onClick = { onSelect(days) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
            ) {
                Text(shortRetention(days), maxLines = 1)
            }
        }
    }
}

@Composable
private fun shortRetention(days: Int): String = when {
    days == 0 -> stringResource(R.string.stats_keep_forever_short)
    days % 365 == 0 -> stringResource(R.string.stats_keep_years_short, days / 365)
    else -> stringResource(R.string.stats_keep_months_short, days / 30)
}

/** "Kept for 1 year" and the like, for the summary on the main page. */
@Composable
internal fun retentionSummary(days: Int): String = when {
    days == 0 -> stringResource(R.string.stats_keep_forever)
    days % 365 == 0 -> pluralStringResource(R.plurals.stats_keep_years, days / 365, days / 365)
    else -> pluralStringResource(R.plurals.stats_keep_months, days / 30, days / 30)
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
            hasData = true,
            canGoBack = true,
        ),
        onBack = {},
        onPeriodChange = {},
        onPrevious = {},
        onNext = {},
        onModeChange = {},
        onRetentionChange = {},
        onBackupChange = {},
        onBackupMessageShown = {},
        onClear = {},
        onShowAll = {},
    )
}
