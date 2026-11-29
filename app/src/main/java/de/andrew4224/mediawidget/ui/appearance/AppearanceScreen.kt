package de.andrew4224.mediawidget.ui.appearance

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.ui.common.SecondsChoice
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.SwitchRow
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography
import de.andrew4224.mediawidget.ui.settings.SettingsUiState
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onCoverColorsChange: (Boolean) -> Unit,
    onProgressIntervalChange: (Int) -> Unit,
) {
    SubPage(stringResource(R.string.settings_appearance_title), onBack) {
        Section(stringResource(R.string.settings_colors_title)) {
            SwitchRow(
                stringResource(R.string.settings_colors_cover),
                state.coverColors,
                onCoverColorsChange
            )
            Text(stringResource(R.string.settings_colors_cover_text), style = typography.bodySmall)
        }
        Section(stringResource(R.string.settings_progress_title)) {
            Text(stringResource(R.string.settings_progress_interval))
            SecondsChoice(
                AppSettings.PROGRESS_INTERVALS,
                state.progressInterval,
                onProgressIntervalChange
            )
            Text(
                if (state.progressInterval == 0) {
                    stringResource(R.string.settings_progress_cost_off)
                } else {
                    stringResource(
                        R.string.settings_progress_cost,
                        cpuLoadPercent(state.progressInterval)
                    )
                },
                style = typography.bodySmall,
                color = colorScheme.primary,
            )
            Text(stringResource(R.string.settings_progress_text), style = typography.bodySmall)
        }
    }
}

// Measured on a test device: CPU time of app, launcher and system per widget refresh.
private const val REFRESH_CPU_MS = 156

private fun cpuLoadPercent(intervalSeconds: Int): Int =
    (REFRESH_CPU_MS / (intervalSeconds * 10f)).roundToInt().coerceAtLeast(1)

@Preview(name = "Appearance", showBackground = true)
@Composable
private fun AppearanceScreenPreview() {
    AppearanceScreen(SettingsUiState(), {}, {}, {})
}
