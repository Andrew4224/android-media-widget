package de.andrew4224.mediawidget.ui.stats

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.stats.AppColors
import de.andrew4224.mediawidget.stats.Ranked
import de.andrew4224.mediawidget.stats.StatsDatabase
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.stats.StatsRecorder
import de.andrew4224.mediawidget.stats.bucketBounds
import de.andrew4224.mediawidget.stats.bucketTotals
import de.andrew4224.mediawidget.stats.periodStart
import de.andrew4224.mediawidget.stats.summarize
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

enum class BackupMessage { INCLUDED, DEVICE_ONLY, FAILED }

data class AppShare(val packageName: String, val label: String, val color: Int, val millis: Long)

data class StatsUiState(
    val mode: StatsMode = StatsMode.OFF,
    val retentionDays: Int = AppSettings.DEFAULT_STATS_RETENTION,
    val backup: Boolean = false,
    /** Result of the last backup switch, shown once as a toast. */
    val backupMessage: BackupMessage? = null,
    val period: StatsPeriod = StatsPeriod.DAY,
    /** 0 is the current period, -1 the one before and so on. */
    val offset: Int = 0,
    val start: LocalDate = LocalDate.now(),
    /** Listening time per player for each bar. */
    val bars: List<Map<String, Long>> = emptyList(),
    /** Players of the period, longest first; the bars are stacked in this order. */
    val apps: List<AppShare> = emptyList(),
    val totalMillis: Long = 0,
    val artists: List<Ranked> = emptyList(),
    val titles: List<Ranked> = emptyList(),
    val hasData: Boolean = false,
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
                    backupMessage = when {
                        !moved -> BackupMessage.FAILED
                        enabled -> BackupMessage.INCLUDED
                        else -> BackupMessage.DEVICE_ONLY
                    },
                )
            }
        }
    }

    fun backupMessageShown() = _uiState.update { it.copy(backupMessage = null) }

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
                    backupMessage = it.backupMessage,
                )
            }
        }
    }

    private fun compute(database: StatsDatabase, request: StatsUiState): StatsUiState {
        val zone = ZoneId.systemDefault()
        val firstDayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
        val start = periodStart(request.period, LocalDate.now(zone), request.offset, firstDayOfWeek)
        val bounds = bucketBounds(request.period, start, zone)
        val records = database.query(bounds.first(), bounds.last())
        val summary = summarize(records, bounds.first(), bounds.last())
        val earliest = database.earliestStart()
        return request.copy(
            start = start,
            bars = bucketTotals(records, bounds),
            apps = summary.apps.map { (packageName, millis) ->
                AppShare(packageName, label(packageName), AppColors.of(app, packageName), millis)
            },
            totalMillis = summary.totalMillis,
            artists = summary.artists,
            titles = summary.titles,
            hasData = earliest != null,
            canGoBack = earliest != null && earliest < bounds.first(),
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
        val Factory = viewModelFactory {
            initializer { StatsViewModel(checkNotNull(this[APPLICATION_KEY])) }
        }
    }
}
