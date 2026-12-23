package de.andrew4224.mediawidget.ui.stats

import android.os.Bundle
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

class StatsFragment : Fragment() {

    private val viewModel: StatsViewModel by activityViewModels { StatsViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                StatsScreen(
                    state = state,
                    onBack = { parentFragmentManager.popBackStack() },
                    onPeriodChange = viewModel::selectPeriod,
                    onPrevious = viewModel::previous,
                    onNext = viewModel::next,
                    onModeChange = viewModel::setMode,
                    onRetentionChange = viewModel::setRetention,
                    onBackupChange = viewModel::setBackup,
                    onBackupMessageShown = viewModel::backupMessageShown,
                    onClear = viewModel::clear,
                    onShowAll = { kind ->
                        parentFragmentManager.commit {
                            setReorderingAllowed(true)
                            replace(android.R.id.content, StatsListFragment.newInstance(kind))
                            addToBackStack(null)
                        }
                    },
                )
            }
        }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}
