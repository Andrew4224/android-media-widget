package de.andrew4224.mediawidget.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.andrew4224.mediawidget.ui.appearance.AppearanceFragment
import de.andrew4224.mediawidget.ui.playbutton.PlayButtonFragment
import de.andrew4224.mediawidget.ui.players.PlayersFragment
import de.andrew4224.mediawidget.ui.stats.StatsFragment
import de.andrew4224.mediawidget.ui.stats.StatsViewModel

class SettingsFragment : Fragment() {

    private val viewModel: SettingsViewModel by activityViewModels { SettingsViewModel.Factory }
    private val statsViewModel: StatsViewModel by activityViewModels { StatsViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val stats by statsViewModel.uiState.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    onOpenNotificationSettings = {
                        startActivity(Intent(ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onOpenPlayers = { openPage(PlayersFragment()) },
                    onOpenPlayButton = { openPage(PlayButtonFragment()) },
                    onOpenAppearance = { openPage(AppearanceFragment()) },
                    statsMode = stats.mode,
                    statsRetention = stats.retentionDays,
                    onOpenStats = { openPage(StatsFragment()) },
                    onOpenAppInfo = {
                        startActivity(
                            Intent(
                                ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", requireContext().packageName, null)
                            ),
                        )
                    },
                )
            }
        }

    private fun openPage(page: Fragment) {
        parentFragmentManager.commit {
            setReorderingAllowed(true)
            replace(android.R.id.content, page)
            addToBackStack(null)
        }
    }

    override fun onResume() {
        super.onResume()
        // The user may just have come back from the system settings.
        viewModel.refresh()
    }
}
