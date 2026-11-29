package de.andrew4224.mediawidget.ui.playbutton

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.ui.common.SecondsChoice
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.settings.SettingsUiState

@Composable
fun PlayButtonScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onRetryIntervalChange: (Int) -> Unit,
    onRetryDurationChange: (Int) -> Unit,
    onOpenPlayerAfterChange: (Int) -> Unit,
) {
    SubPage(stringResource(R.string.settings_play_title), onBack) {
        Text(stringResource(R.string.settings_play_open_player_text))
        Section(stringResource(R.string.settings_play_retry_interval)) {
            SecondsChoice(AppSettings.RETRY_INTERVALS, state.retryInterval, onRetryIntervalChange)
        }
        Section(stringResource(R.string.settings_play_retry)) {
            SecondsChoice(AppSettings.RETRY_DURATIONS, state.retryDuration, onRetryDurationChange)
        }
        Section(stringResource(R.string.settings_play_open_player)) {
            SecondsChoice(
                AppSettings.OPEN_PLAYER_DELAYS,
                state.openPlayerAfter,
                onOpenPlayerAfterChange
            )
        }
    }
}

@Preview(name = "Play button", showBackground = true)
@Composable
private fun PlayButtonScreenPreview() {
    PlayButtonScreen(SettingsUiState(), {}, {}, {}, {})
}
