package de.andrew4224.mediawidget.ui.playbutton

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.ui.common.HowItWorksCard
import de.andrew4224.mediawidget.ui.common.LabeledChoice
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SectionDivider
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.secondsLabel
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
        HowItWorksCard(
            summary = stringResource(R.string.play_howto_summary),
            details = listOf(R.string.settings_play_open_player_text),
        )
        Section(stringResource(R.string.settings_play_timing)) {
            LabeledChoice(
                stringResource(R.string.settings_play_retry_interval),
                AppSettings.RETRY_INTERVALS,
                state.retryInterval,
                onRetryIntervalChange,
            ) { secondsLabel(it) }
            SectionDivider()
            LabeledChoice(
                stringResource(R.string.settings_play_retry),
                AppSettings.RETRY_DURATIONS,
                state.retryDuration,
                onRetryDurationChange,
            ) { secondsLabel(it) }
            SectionDivider()
            LabeledChoice(
                stringResource(R.string.settings_play_open_player),
                AppSettings.OPEN_PLAYER_DELAYS,
                state.openPlayerAfter,
                onOpenPlayerAfterChange,
            ) { secondsLabel(it) }
        }
    }
}

@Preview(name = "Play button", showBackground = true)
@Composable
private fun PlayButtonScreenPreview() {
    PlayButtonScreen(SettingsUiState(), {}, {}, {}, {})
}
