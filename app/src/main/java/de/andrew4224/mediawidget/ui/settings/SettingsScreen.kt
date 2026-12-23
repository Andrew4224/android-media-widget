package de.andrew4224.mediawidget.ui.settings

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.BuildConfig
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.ui.common.AppTheme
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SettingsButton
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.pageBackground
import de.andrew4224.mediawidget.ui.common.typography
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.ui.players.AllPlayersOffWarning
import de.andrew4224.mediawidget.ui.stats.label
import de.andrew4224.mediawidget.ui.stats.retentionSummary

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenPlayers: () -> Unit,
    onOpenPlayButton: () -> Unit,
    onOpenAppearance: () -> Unit,
    statsMode: StatsMode,
    statsRetention: Int,
    onOpenStats: () -> Unit,
) {
    AppTheme {
        Scaffold(containerColor = pageBackground) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.app_name),
                        style = typography.headlineMedium,
                        color = colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_music_note),
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Section(stringResource(R.string.settings_access_title)) {
                    Text(
                        stringResource(
                            if (state.hasNotificationAccess) R.string.settings_access_granted else R.string.settings_access_missing,
                        ),
                    )
                    Text(
                        stringResource(R.string.settings_access_reason),
                        style = typography.bodySmall
                    )
                    Text(
                        stringResource(
                            if (state.hasNotificationAccess) R.string.settings_access_revoke else R.string.settings_access_restricted,
                        ),
                        style = typography.bodySmall,
                    )
                    SettingsButton(
                        stringResource(R.string.settings_open_access),
                        onOpenNotificationSettings
                    )
                }

                if (state.hasNotificationAccess) {
                    Section(stringResource(R.string.settings_session_title)) {
                        if (state.sessionPackage == null) {
                            Text(stringResource(R.string.settings_session_none))
                        } else {
                            if (state.isRemembered) {
                                Text(stringResource(R.string.settings_session_remembered))
                            }
                            Text(
                                stringResource(
                                    R.string.settings_session_package,
                                    state.sessionLabel ?: state.sessionPackage,
                                ),
                            )
                            if (state.sessionLabel != null) {
                                Text(
                                    state.sessionPackage,
                                    style = typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                stringResource(
                                    R.string.settings_session_track,
                                    state.sessionTitle
                                        ?: stringResource(R.string.widget_unknown_title),
                                ),
                            )
                            if (state.sessionArtist != null) {
                                Text(
                                    stringResource(
                                        R.string.settings_session_artist,
                                        state.sessionArtist
                                    )
                                )
                            }
                        }
                    }
                }

                if (state.hasNotificationAccess) {
                    Section(stringResource(R.string.settings_players_title)) {
                        if (state.players.isEmpty()) {
                            Text(stringResource(R.string.settings_players_none))
                        } else {
                            val enabled = state.players.count { !it.isIgnored }
                            Text(
                                stringResource(
                                    R.string.settings_players_summary,
                                    enabled,
                                    state.players.size
                                )
                            )
                            val favorites = state.players.filter { it.isFavorite }
                            Text(
                                if (favorites.isEmpty()) {
                                    stringResource(R.string.settings_players_no_favorite)
                                } else {
                                    pluralStringResource(
                                        R.plurals.settings_players_favorite_summary,
                                        favorites.size,
                                        favorites.joinToString { it.label },
                                    )
                                },
                            )
                            if (enabled == 0) {
                                AllPlayersOffWarning()
                            }
                            SettingsButton(
                                stringResource(R.string.settings_manage_players),
                                onOpenPlayers
                            )
                        }
                    }
                }

                Section(stringResource(R.string.settings_play_title)) {
                    Text(
                        stringResource(
                            R.string.settings_play_summary,
                            state.retryInterval,
                            state.retryDuration,
                        ),
                    )
                    Text(
                        if (state.openPlayerAfter == 0) {
                            stringResource(R.string.settings_play_summary_no_open)
                        } else {
                            stringResource(
                                R.string.settings_play_summary_open,
                                state.openPlayerAfter
                            )
                        },
                    )
                    SettingsButton(
                        stringResource(R.string.settings_play_open_page),
                        onOpenPlayButton
                    )
                }

                Section(stringResource(R.string.settings_appearance_title)) {
                    Text(
                        stringResource(
                            if (state.coverColors) {
                                R.string.settings_appearance_summary_cover
                            } else {
                                R.string.settings_appearance_summary_system
                            },
                        ),
                    )
                    Text(
                        if (state.progressInterval == 0) {
                            stringResource(R.string.settings_appearance_summary_progress_off)
                        } else {
                            stringResource(
                                R.string.settings_appearance_summary_progress,
                                state.progressInterval,
                            )
                        },
                    )
                    SettingsButton(
                        stringResource(R.string.settings_appearance_open_page),
                        onOpenAppearance
                    )
                }

                Section(stringResource(R.string.stats_title)) {
                    Text(
                        if (statsMode == StatsMode.OFF) {
                            stringResource(R.string.stats_summary_off)
                        } else {
                            stringResource(
                                R.string.stats_summary_on,
                                stringResource(statsMode.label)
                            )
                        },
                    )
                    if (statsMode != StatsMode.OFF) Text(retentionSummary(statsRetention))
                    SettingsButton(stringResource(R.string.stats_open_page), onOpenStats)
                }

                Section(stringResource(R.string.settings_battery_title)) {
                    Text(stringResource(R.string.settings_battery_text))
                    SettingsButton(stringResource(R.string.settings_open_app_info), onOpenAppInfo)
                }

                if (!state.hasWidget) {
                    Section(stringResource(R.string.settings_howto_title)) {
                        Text(stringResource(R.string.settings_howto_text))
                    }
                }

                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Preview(name = "Access granted", showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    SettingsScreen(
        state = SettingsUiState(
            hasNotificationAccess = true,
            sessionPackage = SPOTIFY_PACKAGE,
            sessionLabel = "Spotify",
            sessionTitle = stringResource(R.string.preview_song),
            sessionArtist = stringResource(R.string.preview_artist),
        ),
        onOpenNotificationSettings = {},
        onOpenAppInfo = {},
        onOpenPlayers = {},
        onOpenPlayButton = {},
        onOpenAppearance = {},
        statsMode = StatsMode.OFF,
        statsRetention = AppSettings.DEFAULT_STATS_RETENTION,
        onOpenStats = {},
    )
}

@Preview(name = "No access", showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenNoAccessPreview() {
    SettingsScreen(
        state = SettingsUiState(hasNotificationAccess = false),
        onOpenNotificationSettings = {},
        onOpenAppInfo = {},
        onOpenPlayers = {},
        onOpenPlayButton = {},
        onOpenAppearance = {},
        statsMode = StatsMode.OFF,
        statsRetention = AppSettings.DEFAULT_STATS_RETENTION,
        onOpenStats = {},
    )
}

@Preview(name = "Remembered track", showBackground = true)
@Composable
private fun SettingsScreenRememberedPreview() {
    SettingsScreen(
        state = SettingsUiState(
            hasNotificationAccess = true,
            sessionPackage = SPOTIFY_PACKAGE,
            sessionLabel = "Spotify",
            sessionTitle = stringResource(R.string.preview_song),
            sessionArtist = stringResource(R.string.preview_artist),
            isRemembered = true,
        ),
        onOpenNotificationSettings = {},
        onOpenAppInfo = {},
        onOpenPlayers = {},
        onOpenPlayButton = {},
        onOpenAppearance = {},
        statsMode = StatsMode.OFF,
        statsRetention = AppSettings.DEFAULT_STATS_RETENTION,
        onOpenStats = {},
    )
}

@Preview(name = "Widget placed", showBackground = true)
@Composable
private fun SettingsScreenWidgetPlacedPreview() {
    SettingsScreen(
        state = SettingsUiState(
            hasNotificationAccess = true,
            sessionPackage = SPOTIFY_PACKAGE,
            sessionLabel = "Spotify",
            sessionTitle = stringResource(R.string.preview_song),
            sessionArtist = stringResource(R.string.preview_artist),
            hasWidget = true,
            progressInterval = 0,
            players = listOf(
                PlayerOption(SPOTIFY_PACKAGE, "Spotify", isIgnored = false, isFavorite = true),
                PlayerOption("com.google.android.youtube", "YouTube", isIgnored = true),
            ),
        ),
        onOpenNotificationSettings = {},
        onOpenAppInfo = {},
        onOpenPlayers = {},
        onOpenPlayButton = {},
        onOpenAppearance = {},
        statsMode = StatsMode.OFF,
        statsRetention = AppSettings.DEFAULT_STATS_RETENTION,
        onOpenStats = {},
    )
}
