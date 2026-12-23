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
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class StatsListFragment : Fragment() {

    private val viewModel: StatsViewModel by activityViewModels { StatsViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val kind =
            TopListKind.valueOf(requireArguments().getString(KIND) ?: TopListKind.TITLES.name)
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                StatsListScreen(state, kind, onBack = { parentFragmentManager.popBackStack() })
            }
        }
    }

    companion object {
        private const val KIND = "kind"

        fun newInstance(kind: TopListKind) =
            StatsListFragment().apply { arguments = Bundle().apply { putString(KIND, kind.name) } }
    }
}
