package de.andrew4224.mediawidget.ui.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.media.CoverCache
import de.andrew4224.mediawidget.media.MediaListenerService
import de.andrew4224.mediawidget.media.MediaRepository
import de.andrew4224.mediawidget.media.MediaSessions
import de.andrew4224.mediawidget.media.MediaState
import de.andrew4224.mediawidget.media.PlayerAction
import de.andrew4224.mediawidget.media.PlayerActions
import de.andrew4224.mediawidget.widget.MediaWidget
import de.andrew4224.mediawidget.widget.MediaWidgetReceiver
import de.andrew4224.mediawidget.widget.WidgetStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerOption(
    val packageName: String,
    val label: String,
    val isIgnored: Boolean,
    val isFavorite: Boolean = false,
    /** Extra buttons the player offered last; up to five of them can be shown in the widget. */
    val actions: List<PlayerAction> = emptyList(),
    val widgetActions: List<PlayerAction> = emptyList(),
)

data class SettingsUiState(
    val hasNotificationAccess: Boolean = false,
    val sessionPackage: String? = null,
    val sessionLabel: String? = null,
    val sessionTitle: String? = null,
    val sessionArtist: String? = null,
    val isRemembered: Boolean = false,
    val hasWidget: Boolean = false,
    val progressInterval: Int = AppSettings.DEFAULT_PROGRESS_INTERVAL,
    val openPlayerAfter: Int = AppSettings.DEFAULT_OPEN_PLAYER_AFTER,
    val retryDuration: Int = AppSettings.DEFAULT_RETRY_DURATION,
    val retryInterval: Int = AppSettings.DEFAULT_RETRY_INTERVAL,
    val coverColors: Boolean = true,
    val backgroundOpacity: Int = AppSettings.DEFAULT_BACKGROUND_OPACITY,
    val cornerRadius: Int = AppSettings.DEFAULT_CORNER_RADIUS,
    val textSize: Int = AppSettings.DEFAULT_TEXT_SIZE,
    /** Replaces the system colors; null keeps them. */
    val ownColor: Int? = null,
    val players: List<PlayerOption> = emptyList(),
)

private data class PlaySettings(
    val openPlayerAfter: Int,
    val retryDuration: Int,
    val retryInterval: Int,
    val coverColors: Boolean,
)

/** Dependencies are passed in as functions so the ViewModel can be unit-tested on the JVM. */
class SettingsViewModel(
    private val checkAccess: () -> Boolean,
    private val checkWidget: () -> Boolean,
    loadProgressInterval: () -> Int,
    private val saveProgressInterval: (Int) -> Unit,
    loadOpenPlayerAfter: () -> Int,
    private val saveOpenPlayerAfter: (Int) -> Unit,
    loadRetryDuration: () -> Int,
    private val saveRetryDuration: (Int) -> Unit,
    loadRetryInterval: () -> Int,
    private val saveRetryInterval: (Int) -> Unit,
    loadCoverColors: () -> Boolean,
    private val saveCoverColors: (Boolean) -> Unit,
    loadBackgroundOpacity: () -> Int,
    private val saveBackgroundOpacity: (Int) -> Unit,
    loadCornerRadius: () -> Int,
    private val saveCornerRadius: (Int) -> Unit,
    loadTextSize: () -> Int,
    private val saveTextSize: (Int) -> Unit,
    loadOwnColor: () -> Int?,
    private val saveOwnColor: (Int?) -> Unit,
    private val loadPlayers: () -> List<PlayerOption>,
    private val savePlayerIgnored: (String, Boolean) -> Unit,
    private val saveFavorite: (String, Boolean) -> Unit,
    private val saveWidgetActions: (String, List<PlayerAction>) -> Unit,
    private val forgetPlayer: (String) -> Unit,
    private val savePlayerOrder: (List<String>) -> Unit,
    private val appLabel: (String) -> String?,
    mediaState: StateFlow<MediaState>,
    private val refreshMedia: () -> Unit,
    private val updateWidgets: suspend () -> Unit,
) : ViewModel() {

    private val hasAccess = MutableStateFlow(checkAccess())
    private val hasWidget = MutableStateFlow(checkWidget())
    private val progressInterval = MutableStateFlow(loadProgressInterval())
    private val openPlayerAfter = MutableStateFlow(loadOpenPlayerAfter())
    private val retryDuration = MutableStateFlow(loadRetryDuration())
    private val retryInterval = MutableStateFlow(loadRetryInterval())
    private val coverColors = MutableStateFlow(loadCoverColors())
    private val backgroundOpacity = MutableStateFlow(loadBackgroundOpacity())
    private val cornerRadius = MutableStateFlow(loadCornerRadius())
    private val textSize = MutableStateFlow(loadTextSize())
    private val ownColor = MutableStateFlow(loadOwnColor())
    private val players = MutableStateFlow(loadPlayers())

    val uiState: StateFlow<SettingsUiState> = combine(
        hasAccess,
        hasWidget,
        progressInterval,
        players,
        mediaState,
    ) { access, widget, interval, playerList, media ->
        val active = media as? MediaState.Active
        SettingsUiState(
            hasNotificationAccess = access,
            sessionPackage = active?.packageName,
            sessionLabel = active?.packageName?.let(appLabel),
            sessionTitle = active?.title,
            sessionArtist = active?.artist,
            isRemembered = active?.isRemembered == true,
            hasWidget = widget,
            progressInterval = interval,
            players = playerList,
        )
    }.combine(
        combine(
            openPlayerAfter,
            retryDuration,
            retryInterval,
            coverColors
        ) { openAfter, duration, interval, cover ->
            PlaySettings(openAfter, duration, interval, cover)
        },
    ) { state, play ->
        state.copy(
            openPlayerAfter = play.openPlayerAfter,
            retryDuration = play.retryDuration,
            retryInterval = play.retryInterval,
            coverColors = play.coverColors,
        )
    }.combine(
        combine(
            backgroundOpacity,
            cornerRadius,
            textSize,
            ownColor
        ) { opacity, radius, size, color ->
            WidgetStyle(opacity, radius, size, color)
        },
    ) { state, style ->
        state.copy(
            backgroundOpacity = style.opacityPercent,
            cornerRadius = style.cornerRadiusDp,
            textSize = style.textSizePercent,
            ownColor = style.ownColor,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsUiState(
            hasNotificationAccess = hasAccess.value,
            hasWidget = hasWidget.value,
            progressInterval = progressInterval.value,
            openPlayerAfter = openPlayerAfter.value,
            retryDuration = retryDuration.value,
            retryInterval = retryInterval.value,
            coverColors = coverColors.value,
            backgroundOpacity = backgroundOpacity.value,
            cornerRadius = cornerRadius.value,
            textSize = textSize.value,
            ownColor = ownColor.value,
            players = players.value,
        ),
    )

    fun refresh() {
        val access = checkAccess()
        val accessChanged = access != hasAccess.value
        hasAccess.value = access
        hasWidget.value = checkWidget()
        refreshMedia()
        players.value = loadPlayers()
        if (accessChanged) {
            // The widget may still show "grant access" (or vice versa).
            viewModelScope.launch { updateWidgets() }
        }
    }

    fun setProgressInterval(seconds: Int) {
        saveProgressInterval(seconds)
        progressInterval.value = seconds
        refreshMedia()
        viewModelScope.launch { updateWidgets() }
    }

    fun setRetryInterval(seconds: Int) {
        saveRetryInterval(seconds)
        retryInterval.value = seconds
    }

    fun setRetryDuration(seconds: Int) {
        saveRetryDuration(seconds)
        retryDuration.value = seconds
    }

    fun setOpenPlayerAfter(seconds: Int) {
        saveOpenPlayerAfter(seconds)
        openPlayerAfter.value = seconds
    }

    fun setCoverColors(enabled: Boolean) {
        saveCoverColors(enabled)
        coverColors.value = enabled
        refreshMedia()
        viewModelScope.launch { updateWidgets() }
    }

    fun setBackgroundOpacity(percent: Int) {
        saveBackgroundOpacity(percent)
        backgroundOpacity.value = percent
        viewModelScope.launch { updateWidgets() }
    }

    fun setCornerRadius(dp: Int) {
        saveCornerRadius(dp)
        cornerRadius.value = dp
        viewModelScope.launch { updateWidgets() }
    }

    fun setTextSize(percent: Int) {
        saveTextSize(percent)
        textSize.value = percent
        viewModelScope.launch { updateWidgets() }
    }

    fun setOwnColor(color: Int?) {
        saveOwnColor(color)
        ownColor.value = color
        viewModelScope.launch { updateWidgets() }
    }

    fun setPlayerEnabled(packageName: String, enabled: Boolean) =
        changePlayers { savePlayerIgnored(packageName, !enabled) }

    fun setFavorite(packageName: String, favorite: Boolean) =
        changePlayers { saveFavorite(packageName, favorite) }

    fun setWidgetActionEnabled(packageName: String, action: PlayerAction, enabled: Boolean) {
        val current =
            players.value.firstOrNull { it.packageName == packageName }?.widgetActions.orEmpty()
        if (enabled && current.size >= PlayerActions.MAX_CHOSEN) return
        changePlayers {
            saveWidgetActions(
                packageName,
                if (enabled) current + action else current - action
            )
        }
    }

    fun forget(packageName: String) = changePlayers { forgetPlayer(packageName) }

    fun setPlayerOrder(packageNames: List<String>) = changePlayers { savePlayerOrder(packageNames) }

    private fun changePlayers(change: () -> Unit) {
        change()
        refreshMedia()
        players.value = loadPlayers()
        viewModelScope.launch { updateWidgets() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                SettingsViewModel(
                    checkAccess = { MediaSessions.hasNotificationAccess(app) },
                    checkWidget = {
                        AppWidgetManager.getInstance(app)
                            .getAppWidgetIds(ComponentName(app, MediaWidgetReceiver::class.java))
                            .isNotEmpty()
                    },
                    loadProgressInterval = { AppSettings.progressInterval(app) },
                    saveProgressInterval = { AppSettings.setProgressInterval(app, it) },
                    loadOpenPlayerAfter = { AppSettings.openPlayerAfter(app) },
                    saveOpenPlayerAfter = { AppSettings.setOpenPlayerAfter(app, it) },
                    loadRetryDuration = { AppSettings.retryDuration(app) },
                    saveRetryDuration = { AppSettings.setRetryDuration(app, it) },
                    loadRetryInterval = { AppSettings.retryInterval(app) },
                    saveRetryInterval = { AppSettings.setRetryInterval(app, it) },
                    loadCoverColors = { AppSettings.coverColors(app) },
                    saveCoverColors = { AppSettings.setCoverColors(app, it) },
                    loadBackgroundOpacity = { AppSettings.backgroundOpacity(app) },
                    saveBackgroundOpacity = {
                        AppSettings.setBackgroundOpacity(app, it)
                        WidgetStyle.refresh(app)
                    },
                    loadCornerRadius = { AppSettings.cornerRadius(app) },
                    saveCornerRadius = {
                        AppSettings.setCornerRadius(app, it)
                        WidgetStyle.refresh(app)
                    },
                    loadTextSize = { AppSettings.textSize(app) },
                    saveTextSize = {
                        AppSettings.setTextSize(app, it)
                        WidgetStyle.refresh(app)
                    },
                    loadOwnColor = { AppSettings.ownColor(app) },
                    saveOwnColor = {
                        AppSettings.setOwnColor(app, it)
                        WidgetStyle.refresh(app)
                    },
                    loadPlayers = { loadPlayers(app) },
                    savePlayerIgnored = { packageName, ignored ->
                        AppSettings.setPlayerIgnored(app, packageName, ignored)
                    },
                    saveFavorite = { packageName, favorite ->
                        AppSettings.setFavorite(app, packageName, favorite)
                    },
                    saveWidgetActions = { packageName, actions ->
                        PlayerActions.choose(app, packageName, actions)
                    },
                    forgetPlayer = { forgetPlayers(app, listOf(it)) },
                    savePlayerOrder = { AppSettings.setPlayerOrder(app, it) },
                    appLabel = { packageName ->
                        runCatching {
                            app.packageManager.getApplicationInfo(
                                packageName,
                                0
                            )
                        }.getOrNull()
                            ?.let { app.packageManager.getApplicationLabel(it).toString() }
                    },
                    mediaState = MediaRepository.state,
                    refreshMedia = {
                        MediaListenerService.ensureConnected(app)
                        MediaRepository.refresh(app)
                    },
                    updateWidgets = { MediaWidget().updateAll(app) },
                )
            }
        }

        /** Known players in the chosen order; uninstalled ones are forgotten on the way. */
        private fun loadPlayers(context: Context): List<PlayerOption> {
            val packageManager = context.packageManager
            val ignored = AppSettings.ignoredPlayers(context)
            val favorites = AppSettings.favoritePlayers(context)
            val (installed, uninstalled) = AppSettings.playerOrder(context)
                .map { it to runCatching { packageManager.getApplicationInfo(it, 0) }.getOrNull() }
                .partition { it.second != null }
            forgetPlayers(context, uninstalled.map { it.first })
            return installed.map { (packageName, info) ->
                PlayerOption(
                    packageName = packageName,
                    label = packageManager.getApplicationLabel(checkNotNull(info)).toString(),
                    isIgnored = packageName in ignored,
                    isFavorite = packageName in favorites,
                    actions = PlayerActions.known(context, packageName),
                    widgetActions = PlayerActions.chosen(context, packageName),
                )
            }
        }

        private fun forgetPlayers(context: Context, packageNames: List<String>) {
            AppSettings.forgetPlayers(context, packageNames)
            packageNames.forEach {
                CoverCache.forget(context, it)
                PlayerActions.forget(context, it)
            }
        }
    }
}
