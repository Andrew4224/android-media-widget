package de.andrew4224.mediawidget.ui.stats

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.stats.AppColors
import de.andrew4224.mediawidget.stats.ExportFormat
import de.andrew4224.mediawidget.stats.PlayRecord
import de.andrew4224.mediawidget.stats.Ranked
import de.andrew4224.mediawidget.stats.StatsDatabase
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.stats.StatsRecorder
import de.andrew4224.mediawidget.stats.bucketBounds
import de.andrew4224.mediawidget.stats.bucketTotals
import de.andrew4224.mediawidget.stats.exportRecords
import de.andrew4224.mediawidget.stats.hourTotals
import de.andrew4224.mediawidget.stats.listeningStreak
import de.andrew4224.mediawidget.stats.newArtists
import de.andrew4224.mediawidget.stats.newTitles
import de.andrew4224.mediawidget.stats.parseExport
import de.andrew4224.mediawidget.stats.periodStart
import de.andrew4224.mediawidget.stats.summarize
import de.andrew4224.mediawidget.stats.weekdayAverages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

enum class StatsMessage {
    BACKUP_INCLUDED, BACKUP_DEVICE_ONLY, BACKUP_FAILED,
    EXPORTED, EXPORT_FAILED,
    IMPORTED, IMPORTED_NOTHING, IMPORT_FAILED,
}

/** Today and this week at a glance, for the home page. */
data class StatsOverview(
    val todayMillis: Long = 0,
    /** Average of the last seven days before today that were recorded; null without any. */
    val dailyAverageMillis: Long? = null,
    /** Listening time of the last seven days, today last. */
    val lastDays: List<Long> = emptyList(),
    val weekMillis: Long = 0,
    val weekTopArtist: String? = null,
    val weekTopApp: String? = null,
    val streakDays: Int = 0,
    /** Hour of the day with the most listening in the last weeks. */
    val peakHour: Int? = null,
    /** Last heard titles, newest first; only favorites have titles. */
    val recent: List<PlayRecord> = emptyList(),
)

data class AppShare(val packageName: String, val label: String, val color: Int, val millis: Long)

data class StatsUiState(
    val mode: StatsMode = StatsMode.OFF,
    val retentionDays: Int = AppSettings.DEFAULT_STATS_RETENTION,
    val backup: Boolean = false,
    /** Result of the last backup switch or export, shown once as a toast. */
    val message: StatsMessage? = null,
    /** Plays added by the last import, for its message. */
    val importedCount: Int = 0,
    val period: StatsPeriod = StatsPeriod.DAY,
    /** 0 is the current period, -1 the one before and so on. */
    val offset: Int = 0,
    val start: LocalDate = LocalDate.now(),
    /** Listening time per player for each bar. */
    val bars: List<Map<String, Long>> = emptyList(),
    /** Players of the period, longest first; the bars are stacked in this order. */
    val apps: List<AppShare> = emptyList(),
    val totalMillis: Long = 0,
    /**
     * Listening time of the period before; for the current period only up to the same point in
     * time. Null if nothing was recorded before this period.
     */
    val previousMillis: Long? = null,
    val artists: List<Ranked> = emptyList(),
    val titles: List<Ranked> = emptyList(),
    /** Artists and titles of the period not played before it; only when there is data before it. */
    val newArtists: List<Ranked> = emptyList(),
    val newTitles: List<Ranked> = emptyList(),
    /** Listening time per hour of the day over the period; empty for a single day. */
    val hours: List<Long> = emptyList(),
    /** Average listening time per weekday, starting with the first day of the week; only for months and years. */
    val weekdays: List<Pair<DayOfWeek, Long>> = emptyList(),
    val hasData: Boolean = false,
    val overview: StatsOverview = StatsOverview(),
    val canGoBack: Boolean = false,
) {
    val canGoForward: Boolean get() = offset < 0
}

class StatsViewModel(private val app: Application) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StatsUiState(
            mode = AppSettings.statsMode(app),
            retentionDays = AppSettings.statsRetention(app),
            backup = AppSettings.statsBackup(app),
        ),
    )
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    private var loading: Job? = null

    fun refresh() = load()

    /** Shows the current [period], e.g. when coming from the home page. */
    fun showPeriod(period: StatsPeriod) {
        _uiState.update { it.copy(period = period, offset = 0) }
        load()
    }

    fun selectPeriod(period: StatsPeriod) {
        if (period == _uiState.value.period) return
        _uiState.update { it.copy(period = period, offset = 0) }
        load()
    }

    fun previous() {
        if (!_uiState.value.canGoBack) return
        _uiState.update { it.copy(offset = it.offset - 1) }
        load()
    }

    fun next() {
        if (!_uiState.value.canGoForward) return
        _uiState.update { it.copy(offset = it.offset + 1) }
        load()
    }

    fun setMode(mode: StatsMode) {
        AppSettings.setStatsMode(app, mode)
        _uiState.update { it.copy(mode = mode) }
        load()
    }

    fun setRetention(days: Int) {
        AppSettings.setStatsRetention(app, days)
        _uiState.update { it.copy(retentionDays = days) }
        viewModelScope.launch {
            StatsRecorder.applyRetention(app)
            load()
        }
    }

    fun setBackup(enabled: Boolean) {
        _uiState.update { it.copy(backup = enabled) }
        viewModelScope.launch {
            val moved = StatsRecorder.setBackup(app, enabled)
            _uiState.update {
                it.copy(
                    backup = if (moved) enabled else !enabled,
                    message = when {
                        !moved -> StatsMessage.BACKUP_FAILED
                        enabled -> StatsMessage.BACKUP_INCLUDED
                        else -> StatsMessage.BACKUP_DEVICE_ONLY
                    },
                )
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    fun export(uri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            val exported = runCatching {
                val records = StatsRecorder.read(app) { it.query(Long.MIN_VALUE, Long.MAX_VALUE) }
                val text = exportRecords(records, format, ::label, ZoneId.systemDefault())
                withContext(Dispatchers.IO) {
                    checkNotNull(app.contentResolver.openOutputStream(uri, "wt")).use {
                        it.write(text.toByteArray())
                    }
                }
            }.isSuccess
            _uiState.update {
                it.copy(message = if (exported) StatsMessage.EXPORTED else StatsMessage.EXPORT_FAILED)
            }
        }
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            val added = runCatching {
                val text = withContext(Dispatchers.IO) {
                    checkNotNull(app.contentResolver.openInputStream(uri)).use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                }
                StatsRecorder.import(app, parseExport(text))
            }.getOrNull()
            _uiState.update {
                it.copy(
                    message = when {
                        added == null -> StatsMessage.IMPORT_FAILED
                        added == 0 -> StatsMessage.IMPORTED_NOTHING
                        else -> StatsMessage.IMPORTED
                    },
                    importedCount = added ?: 0,
                )
            }
            if (added != null && added > 0) load()
        }
    }

    fun clear() {
        viewModelScope.launch {
            StatsRecorder.clear(app)
            load()
        }
    }

    private fun load() {
        val request = _uiState.value
        loading?.cancel()
        loading = viewModelScope.launch {
            val loaded = StatsRecorder.read(app) { compute(it, request) }
            _uiState.update {
                loaded.copy(
                    mode = it.mode,
                    retentionDays = it.retentionDays,
                    backup = it.backup,
                    message = it.message,
                    importedCount = it.importedCount,
                )
            }
        }
    }

    private fun compute(database: StatsDatabase, request: StatsUiState): StatsUiState {
        val zone = ZoneId.systemDefault()
        val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
        val today = LocalDate.now(zone)
        val start = periodStart(request.period, today, request.offset, firstDayOfWeek)
        val bounds = bucketBounds(request.period, start, zone)
        val records = database.query(bounds.first(), bounds.last())
        val summary = summarize(records, bounds.first(), bounds.last())
        val earliest = database.earliestStart()

        // Days before the first record or after today would only pull the averages down.
        fun date(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        val firstDay = maxOf(start, earliest?.let(::date) ?: start)
        val lastDay = minOf(today, date(bounds.last() - 1))
        val weekdays =
            if (request.period == StatsPeriod.MONTH || request.period == StatsPeriod.YEAR) {
                val averages = weekdayAverages(records, firstDay, lastDay, zone)
                List(7) { firstDayOfWeek.plus(it.toLong()) }.map { it to averages.getValue(it) }
            } else {
                emptyList()
            }
        val hasEarlier = earliest != null && earliest < bounds.first()
        val previousStart = periodStart(request.period, today, request.offset - 1, firstDayOfWeek)
        val previousBounds = bucketBounds(request.period, previousStart, zone)
        val previousEnd = if (request.offset == 0) {
            minOf(
                previousBounds.last(),
                previousBounds.first() + System.currentTimeMillis() - bounds.first()
            )
        } else {
            previousBounds.last()
        }
        val previousMillis = if (hasEarlier) {
            summarize(
                database.query(previousBounds.first(), previousEnd),
                previousBounds.first(),
                previousEnd
            )
                .totalMillis
        } else {
            null
        }
        val hours = if (request.period == StatsPeriod.DAY) {
            emptyList()
        } else {
            hourTotals(records, bounds.first(), bounds.last(), zone)
        }
        return request.copy(
            overview = overview(database, today, zone, firstDayOfWeek, earliest),
            start = start,
            bars = bucketTotals(records, bounds),
            apps = summary.apps.map { (packageName, millis) ->
                AppShare(packageName, label(packageName), AppColors.of(app, packageName), millis)
            },
            totalMillis = summary.totalMillis,
            artists = summary.artists,
            titles = summary.titles,
            previousMillis = previousMillis,
            newArtists = if (hasEarlier) {
                newArtists(summary.artists, database.artistsBefore(bounds.first()))
            } else {
                emptyList()
            },
            newTitles = if (hasEarlier) {
                newTitles(summary.titles, database.titlesBefore(bounds.first()))
            } else {
                emptyList()
            },
            hours = hours,
            weekdays = weekdays,
            hasData = earliest != null,
            canGoBack = hasEarlier,
        )
    }

    private fun overview(
        database: StatsDatabase,
        today: LocalDate,
        zone: ZoneId,
        firstDayOfWeek: DayOfWeek,
        earliest: Long?,
    ): StatsOverview {
        val first = today.minusDays(OVERVIEW_DAYS - 1L)
        val dayBounds = (0..OVERVIEW_DAYS).map {
            first.plusDays(it.toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        }
        val records = database.query(dayBounds.first(), dayBounds.last())
        val daily = bucketTotals(records, dayBounds).map { it.values.sum() }
        val earliestDay = earliest?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        val averageDays = (1..7).filter { daysAgo ->
            earliestDay != null && !today.minusDays(daysAgo.toLong()).isBefore(earliestDay)
        }
        val weekBounds = bucketBounds(
            StatsPeriod.WEEK,
            periodStart(StatsPeriod.WEEK, today, 0, firstDayOfWeek),
            zone
        )
        val week = summarize(records, weekBounds.first(), weekBounds.last())
        val hours = hourTotals(records, dayBounds.first(), dayBounds.last(), zone)
        return StatsOverview(
            todayMillis = daily.last(),
            dailyAverageMillis = averageDays.takeIf { it.isNotEmpty() }
                ?.let { days -> days.sumOf { daily[daily.lastIndex - it] } / days.size },
            lastDays = daily.takeLast(7),
            weekMillis = week.totalMillis,
            weekTopArtist = week.artists.firstOrNull()?.name,
            weekTopApp = week.apps.firstOrNull()?.first?.let(::label),
            streakDays = listeningStreak(daily),
            peakHour = hours.indices.maxBy { hours[it] }.takeIf { hours[it] > 0 },
            recent = database.recentTitles(RECENT_COUNT),
        )
    }

    private fun label(packageName: String): String = runCatching {
        app.packageManager.getApplicationLabel(
            app.packageManager.getApplicationInfo(
                packageName,
                0
            )
        )
            .toString()
    }.getOrDefault(packageName)

    companion object {
        /** Days the home page looks back for the streak and the busiest hour. */
        private const val OVERVIEW_DAYS = 42
        private const val RECENT_COUNT = 5

        val Factory = viewModelFactory {
            initializer { StatsViewModel(checkNotNull(this[APPLICATION_KEY])) }
        }
    }
}
