package credit.trace.feature.reputation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.TcSubTabBar
import credit.trace.feature.UiState
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Reputation — the product's central idea, and the longest screen in the app.
 *
 * Stacked naively this would be a 4,000pt scroll, so it is split behind a sticky sub-tab bar.
 * Each section is its own composable and shares components with Score history, which reuses the
 * trend chart and signal breakdown verbatim.
 */
@Composable
fun ReputationScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: ReputationViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.onEvent(ReputationEvent.Refresh) }
        is UiState.Content<ReputationUiState> ->
            ReputationContent(s.data, tab, viewModel::onEvent, nav, modifier)
    }
}

@Composable
fun ReputationContent(
    state: ReputationUiState,
    tab: Int,
    onEvent: (ReputationEvent) -> Unit,
    nav: ScreenNav = ScreenNav(),
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        TcTopBar(title = stringResource(Res.string.reputation_title))
        TcSubTabBar(reputationTabs.map { stringResource(it) }, tab, { onEvent(ReputationEvent.SelectTab(it)) })

        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
            when (tab) {
                0 -> ScoreSection(state)
                1 -> SignalsSection(state, nav)
                2 -> AttestationsSection(state.attestations)
                else -> DecaySection(state.decay)
            }
        }
    }
}

/** Sub-tab labels — UI copy, so they live with the screen rather than in the domain. */
private val reputationTabs = listOf(
    Res.string.reputation_tab_score,
    Res.string.reputation_tab_signals,
    Res.string.reputation_tab_attestations,
    Res.string.reputation_tab_decay,
)
