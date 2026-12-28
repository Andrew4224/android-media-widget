package de.andrew4224.mediawidget.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.stats.ExportFormat
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.ui.common.ChoicePills
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.SwitchRow
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** What is recorded and what happens with the data: backup, export, import and deleting. */
@Composable
fun StatsSettingsScreen(
    state: StatsUiState,
    onBack: () -> Unit,
    onModeChange: (StatsMode) -> Unit,
    onRetentionChange: (Int) -> Unit,
    onBackupChange: (Boolean) -> Unit,
    onMessageShown: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onImport: () -> Unit,
    onClear: () -> Unit,
) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var pendingBackup by rememberSaveable { mutableStateOf<Boolean?>(null) }
    SubPage(
        stringResource(R.string.stats_settings_title),
        onBack,
        overlay = { MessageToast(state.message, state.importedCount, onMessageShown) },
    ) {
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
        }
        Section(stringResource(R.string.stats_backup_title)) {
            SwitchRow(stringResource(R.string.stats_backup), state.backup) { pendingBackup = it }
            Text(stringResource(R.string.stats_backup_text), style = typography.bodySmall)
        }
        Section(stringResource(R.string.stats_export_title)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportFormat.entries.forEach { format ->
                    OutlinedButton(onClick = { onExport(format) }, enabled = state.hasData) {
                        Text(format.name)
                    }
                }
            }
            Text(stringResource(R.string.stats_export_text), style = typography.bodySmall)
            OutlinedButton(onClick = onImport) {
                Text(stringResource(R.string.stats_import_button))
            }
            Text(stringResource(R.string.stats_import_text), style = typography.bodySmall)
        }
        Section(stringResource(R.string.stats_delete_title)) {
            OutlinedButton(onClick = { confirmClear = true }) {
                Text(stringResource(R.string.stats_delete))
            }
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
private fun BoxScope.MessageToast(message: StatsMessage?, importedCount: Int, onShown: () -> Unit) {
    var shown by remember { mutableStateOf<StatsMessage?>(null) }
    var shownCount by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        shown = message
        shownCount = importedCount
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
        val failed = shown == StatsMessage.BACKUP_FAILED || shown == StatsMessage.EXPORT_FAILED ||
                shown == StatsMessage.IMPORT_FAILED
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (failed) colorScheme.error else colorResource(R.color.toast_success),
            contentColor = if (failed) colorScheme.onError else Color.White,
            shadowElevation = 6.dp,
        ) {
            Text(
                if (shown == StatsMessage.IMPORTED) {
                    pluralStringResource(R.plurals.stats_import_done, shownCount, shownCount)
                } else {
                    stringResource(
                        when (shown) {
                            StatsMessage.BACKUP_INCLUDED -> R.string.stats_backup_done_on
                            StatsMessage.BACKUP_DEVICE_ONLY -> R.string.stats_backup_done_off
                            StatsMessage.EXPORTED -> R.string.stats_export_done
                            StatsMessage.EXPORT_FAILED -> R.string.stats_export_failed
                            StatsMessage.IMPORTED_NOTHING -> R.string.stats_import_nothing
                            StatsMessage.IMPORT_FAILED -> R.string.stats_import_failed
                            else -> R.string.stats_backup_failed
                        },
                    )
                },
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
    ChoicePills(AppSettings.STATS_RETENTIONS, selected, onSelect) { shortRetention(it) }
}

@Composable
private fun shortRetention(days: Int): String = when {
    days == 0 -> stringResource(R.string.stats_keep_forever_short)
    days % 365 == 0 -> stringResource(R.string.stats_keep_years_short, days / 365)
    else -> stringResource(R.string.stats_keep_months_short, days / 30)
}

@Preview(name = "Statistics settings", showBackground = true)
@Composable
private fun StatsSettingsScreenPreview() {
    StatsSettingsScreen(
        state = StatsUiState(mode = StatsMode.FAVORITES, hasData = true),
        onBack = {},
        onModeChange = {},
        onRetentionChange = {},
        onBackupChange = {},
        onMessageShown = {},
        onExport = {},
        onImport = {},
        onClear = {},
    )
}
