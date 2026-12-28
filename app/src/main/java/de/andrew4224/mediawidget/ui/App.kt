package de.andrew4224.mediawidget.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaRepository
import de.andrew4224.mediawidget.stats.ExportFormat
import de.andrew4224.mediawidget.ui.appearance.AppearanceScreen
import de.andrew4224.mediawidget.ui.common.AppTheme
import de.andrew4224.mediawidget.ui.common.BackHandler
import de.andrew4224.mediawidget.ui.common.cardBackground
import de.andrew4224.mediawidget.ui.common.pageBackground
import de.andrew4224.mediawidget.ui.home.HomeScreen
import de.andrew4224.mediawidget.ui.playbutton.PlayButtonScreen
import de.andrew4224.mediawidget.ui.players.PlayersScreen
import de.andrew4224.mediawidget.ui.settings.SettingsScreen
import de.andrew4224.mediawidget.ui.settings.SettingsViewModel
import de.andrew4224.mediawidget.ui.stats.StatsListScreen
import de.andrew4224.mediawidget.ui.stats.StatsScreen
import de.andrew4224.mediawidget.ui.stats.StatsSettingsScreen
import de.andrew4224.mediawidget.ui.stats.StatsViewModel
import de.andrew4224.mediawidget.ui.stats.TopListKind

enum class Tab(val icon: Int, val label: Int) {
    HOME(R.drawable.ic_home, R.string.tab_home),
    PLAYERS(R.drawable.ic_library_music, R.string.tab_players),
    STATS(R.drawable.ic_bar_chart, R.string.tab_stats),
    SETTINGS(R.drawable.ic_settings, R.string.tab_settings),
}

/** What the pages need from the activity: system screens, files and the players. */
class AppActions(
    val openNotificationSettings: () -> Unit,
    val openAppInfo: () -> Unit,
    val export: (ExportFormat) -> Unit,
    val import: () -> Unit,
    val canPinWidget: Boolean,
    val pinWidget: () -> Unit,
    val hasFavorite: () -> Boolean,
    val openPlayer: (packageName: String?, play: Boolean) -> Unit,
    val playback: (command: String) -> Unit,
)

private const val APPEARANCE = "appearance"
private const val PLAY_BUTTON = "play_button"
private const val STATS_SETTINGS = "stats_settings"
private const val STATS_LIST = "stats_list:"
private const val PAGE_SEPARATOR = ","

private fun pagesOf(stack: String) = stack.split(PAGE_SEPARATOR).filter { it.isNotEmpty() }

/**
 * The four tabs with a bottom bar. Each tab can open sub pages; back closes them first and then
 * returns to the home tab.
 */
@Composable
fun MediaWidgetApp(
    settingsViewModel: SettingsViewModel,
    statsViewModel: StatsViewModel,
    actions: AppActions,
) {
    val settings by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val stats by statsViewModel.uiState.collectAsStateWithLifecycle()
    val media by MediaRepository.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var stack by rememberSaveable { mutableStateOf("") }
    val pages = pagesOf(stack)
    // Keeps scroll positions and other remembered state of the pages while they are hidden.
    val saveableStates = rememberSaveableStateHolder()

    // Both read the state when they run: Compose may keep an older instance of them, and a
    // captured list of pages would then be outdated.
    fun open(page: String) {
        stack = (pagesOf(stack) + page).joinToString(PAGE_SEPARATOR)
    }

    fun back() {
        val current = pagesOf(stack)
        if (current.isNotEmpty()) {
            // A page opened again later starts at the top; the page below keeps its place.
            saveableStates.removeState(current.last())
            stack = current.dropLast(1).joinToString(PAGE_SEPARATOR)
        } else {
            tab = Tab.HOME
        }
    }

    LifecycleResumeEffect(Unit) {
        // The user may just have come back from the system settings or a player.
        settingsViewModel.refresh()
        statsViewModel.refresh()
        onPauseOrDispose {}
    }
    BackHandler(enabled = pages.isNotEmpty() || tab != Tab.HOME, onBack = ::back)

    AppTheme {
        Scaffold(
            containerColor = pageBackground,
            bottomBar = {
                NavigationBar(containerColor = cardBackground) {
                    Tab.entries.forEach { entry ->
                        NavigationBarItem(
                            selected = entry == tab,
                            onClick = {
                                pagesOf(stack).forEach(saveableStates::removeState)
                                tab = entry
                                stack = ""
                            },
                            icon = { Icon(painterResource(entry.icon), contentDescription = null) },
                            label = { Text(stringResource(entry.label)) },
                        )
                    }
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                AnimatedContent(
                    targetState = tab to pages.lastOrNull(),
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                    label = "page",
                ) { (shownTab, page) ->
                    saveableStates.SaveableStateProvider(page ?: shownTab.name) {
                        when {
                            page == APPEARANCE -> AppearanceScreen(
                                state = settings,
                                onBack = ::back,
                                onCoverColorsChange = settingsViewModel::setCoverColors,
                                onBackgroundOpacityChange = settingsViewModel::setBackgroundOpacity,
                                onCornerRadiusChange = settingsViewModel::setCornerRadius,
                                onTextSizeChange = settingsViewModel::setTextSize,
                                onOwnColorChange = settingsViewModel::setOwnColor,
                                onProgressIntervalChange = settingsViewModel::setProgressInterval,
                            )

                            page == PLAY_BUTTON -> PlayButtonScreen(
                                state = settings,
                                onBack = ::back,
                                onRetryIntervalChange = settingsViewModel::setRetryInterval,
                                onRetryDurationChange = settingsViewModel::setRetryDuration,
                                onOpenPlayerAfterChange = settingsViewModel::setOpenPlayerAfter,
                            )

                            page == STATS_SETTINGS -> StatsSettingsScreen(
                                state = stats,
                                onBack = ::back,
                                onModeChange = statsViewModel::setMode,
                                onRetentionChange = statsViewModel::setRetention,
                                onBackupChange = statsViewModel::setBackup,
                                onMessageShown = statsViewModel::messageShown,
                                onExport = actions.export,
                                onImport = actions.import,
                                onClear = statsViewModel::clear,
                            )

                            page != null && page.startsWith(STATS_LIST) -> StatsListScreen(
                                state = stats,
                                kind = TopListKind.valueOf(page.removePrefix(STATS_LIST)),
                                onBack = ::back,
                                onPeriodChange = statsViewModel::selectPeriod,
                                onPrevious = statsViewModel::previous,
                                onNext = statsViewModel::next,
                            )

                            shownTab == Tab.HOME -> HomeScreen(
                                media = media,
                                settings = settings,
                                stats = stats,
                                hasFavorite = actions.hasFavorite(),
                                canPinWidget = actions.canPinWidget,
                                onCommand = actions.playback,
                                onOpenPlayer = actions.openPlayer,
                                onGrantAccess = actions.openNotificationSettings,
                                onPinWidget = actions.pinWidget,
                                onOpenStats = { period ->
                                    statsViewModel.showPeriod(period)
                                    tab = Tab.STATS
                                },
                                onOpenPlayers = { tab = Tab.PLAYERS },
                            )

                            shownTab == Tab.PLAYERS -> PlayersScreen(
                                players = settings.players,
                                onPlayerEnabledChange = settingsViewModel::setPlayerEnabled,
                                onFavoriteChange = settingsViewModel::setFavorite,
                                onWidgetActionChange = settingsViewModel::setWidgetActionEnabled,
                                onForget = settingsViewModel::forget,
                                onOrderChange = settingsViewModel::setPlayerOrder,
                            )

                            shownTab == Tab.STATS -> StatsScreen(
                                state = stats,
                                onPeriodChange = statsViewModel::selectPeriod,
                                onPrevious = statsViewModel::previous,
                                onNext = statsViewModel::next,
                                onOpenSettings = { open(STATS_SETTINGS) },
                                onShowAll = { kind -> open(STATS_LIST + kind.name) },
                            )

                            else -> SettingsScreen(
                                state = settings,
                                onOpenNotificationSettings = actions.openNotificationSettings,
                                onOpenAppInfo = actions.openAppInfo,
                                onOpenPlayButton = { open(PLAY_BUTTON) },
                                onOpenAppearance = { open(APPEARANCE) },
                            )
                        }
                    }
                }
            }
        }
    }
}
