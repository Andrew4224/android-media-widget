package de.andrew4224.mediawidget.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.ui.platform.ComposeView
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.stats.ExportFormat
import de.andrew4224.mediawidget.ui.settings.SettingsViewModel
import de.andrew4224.mediawidget.ui.stats.StatsViewModel
import de.andrew4224.mediawidget.widget.LaunchPlayerActivity
import de.andrew4224.mediawidget.widget.MediaWidgetReceiver
import de.andrew4224.mediawidget.widget.PlaybackAction
import java.time.LocalDate

/** Hosts [MediaWidgetApp] and does what needs an activity: system screens, files and pinning the widget. */
class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels { SettingsViewModel.Factory }
    private val statsViewModel: StatsViewModel by viewModels { StatsViewModel.Factory }

    private val exportLaunchers = ExportFormat.entries.associateWith { format ->
        registerForActivityResult(ActivityResultContracts.CreateDocument(format.mimeType)) { uri ->
            if (uri != null) statsViewModel.export(uri, format)
        }
    }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) statsViewModel.import(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val widgets = AppWidgetManager.getInstance(this)
        val actions = AppActions(
            openNotificationSettings = { startActivity(Intent(ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
            openAppInfo = {
                startActivity(
                    Intent(
                        ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)
                    ),
                )
            },
            export = { format ->
                exportLaunchers.getValue(format)
                    .launch("media-widget-statistics-${LocalDate.now()}.${format.extension}")
            },
            import = { importLauncher.launch(IMPORT_TYPES) },
            canPinWidget = widgets.isRequestPinAppWidgetSupported,
            pinWidget = {
                widgets.requestPinAppWidget(
                    ComponentName(this, MediaWidgetReceiver::class.java),
                    null,
                    null
                )
            },
            hasFavorite = { AppSettings.preferredFavorite(this) != null },
            openPlayer = { packageName, play ->
                startActivity(
                    Intent(this, LaunchPlayerActivity::class.java)
                        .putExtra(LaunchPlayerActivity.PACKAGE.name, packageName)
                        .putExtra(LaunchPlayerActivity.PLAY.name, play),
                )
            },
            playback = { command -> PlaybackAction.send(this, command) },
        )
        setContentView(
            ComposeView(this).apply {
                setContent { MediaWidgetApp(settingsViewModel, statsViewModel, actions) }
            },
        )
    }

    companion object {
        // Some file managers label CSV files as plain text or binary data.
        private val IMPORT_TYPES = arrayOf("text/*", "application/json", "application/octet-stream")
    }
}
