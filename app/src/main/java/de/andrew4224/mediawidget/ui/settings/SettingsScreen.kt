package de.andrew4224.mediawidget.ui.settings

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.BuildConfig
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.ui.common.AppCard
import de.andrew4224.mediawidget.ui.common.IconBadge
import de.andrew4224.mediawidget.ui.common.NavRow
import de.andrew4224.mediawidget.ui.common.RowGroup
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography

/** The settings tab: the widget's pages and the system settings the app depends on. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenPlayButton: () -> Unit,
    onOpenAppearance: () -> Unit,
) {
    SubPage(stringResource(R.string.settings_title)) {
        if (!state.hasNotificationAccess) AccessMissingCard(onOpenNotificationSettings)

        RowGroup(
            stringResource(R.string.settings_group_widget),
            {
                NavRow(
                    icon = R.drawable.ic_palette,
                    title = stringResource(R.string.settings_appearance_title),
                    subtitle = appearanceSummary(state),
                    onClick = onOpenAppearance,
                )
            },
            {
                NavRow(
                    icon = R.drawable.ic_play,
                    title = stringResource(R.string.settings_play_title),
                    subtitle = playButtonSummary(state),
                    onClick = onOpenPlayButton,
                )
            },
        )

        RowGroup(
            stringResource(R.string.settings_group_system),
            {
                NavRow(
                    icon = R.drawable.ic_notifications,
                    title = stringResource(R.string.settings_access_title),
                    subtitle = stringResource(
                        if (state.hasNotificationAccess) R.string.settings_access_granted else R.string.settings_access_missing_short,
                    ),
                    subtitleColor = if (state.hasNotificationAccess) colorScheme.onSurfaceVariant else colorScheme.error,
                    onClick = onOpenNotificationSettings,
                )
            },
            {
                NavRow(
                    icon = R.drawable.ic_battery,
                    title = stringResource(R.string.settings_battery_title),
                    subtitle = stringResource(R.string.settings_battery_short),
                    onClick = onOpenAppInfo,
                )
            },
        )

        Text(
            stringResource(R.string.settings_battery_text),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (state.hasNotificationAccess) {
            Text(
                stringResource(R.string.settings_access_revoke),
                style = typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AccessMissingCard(onOpenNotificationSettings: () -> Unit) {
    AppCard(color = colorScheme.errorContainer) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    R.drawable.ic_lock,
                    container = colorScheme.error,
                    content = colorScheme.onError
                )
                Spacer(Modifier.width(16.dp))
                Text(
                    stringResource(R.string.settings_access_missing),
                    style = typography.titleMedium,
                    color = colorScheme.onErrorContainer,
                )
            }
            Text(
                stringResource(R.string.settings_access_reason),
                style = typography.bodyMedium,
                color = colorScheme.onErrorContainer,
            )
            Text(
                stringResource(R.string.settings_access_restricted),
                style = typography.bodySmall,
                color = colorScheme.onErrorContainer,
            )
            Button(onClick = onOpenNotificationSettings) {
                Text(stringResource(R.string.settings_open_access))
            }
        }
    }
}

@Composable
private fun appearanceSummary(state: SettingsUiState): String = listOf(
    stringResource(
        when {
            state.coverColors -> R.string.settings_appearance_summary_cover
            state.ownColor != null -> R.string.settings_appearance_summary_own
            else -> R.string.settings_appearance_summary_system
        },
    ),
    stringResource(
        R.string.settings_appearance_summary_shape,
        state.backgroundOpacity,
        state.cornerRadius,
    ),
    if (state.progressInterval == 0) {
        stringResource(R.string.settings_appearance_summary_progress_off)
    } else {
        stringResource(R.string.settings_appearance_summary_progress, state.progressInterval)
    },
).joinToString("\n")

@Composable
private fun playButtonSummary(state: SettingsUiState): String = listOf(
    stringResource(R.string.settings_play_summary, state.retryInterval, state.retryDuration),
    if (state.openPlayerAfter == 0) {
        stringResource(R.string.settings_play_summary_no_open)
    } else {
        stringResource(R.string.settings_play_summary_open, state.openPlayerAfter)
    },
).joinToString("\n")

@Preview(name = "Settings", showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    SettingsScreen(SettingsUiState(hasNotificationAccess = true), {}, {}, {}, {})
}

@Preview(name = "No access", showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenNoAccessPreview() {
    SettingsScreen(SettingsUiState(hasNotificationAccess = false), {}, {}, {}, {})
}
