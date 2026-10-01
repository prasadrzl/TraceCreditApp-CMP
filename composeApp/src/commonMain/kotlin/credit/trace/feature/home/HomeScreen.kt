package credit.trace.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.feature.UiState
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcOverflowAction
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatusLine
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Home — protocol overview, no wallet required.
 *
 * Two adaptations from the web dashboard carry the most weight here: the five-column at-risk table
 * becomes two-line rows, and the Refresh button becomes pull-to-refresh (the gesture is wired when
 * the repositories land; the button is deliberately absent rather than ported).
 */
/**
 * Route entry: the only place that knows a ViewModel exists.
 *
 * Splitting this from [HomeContent] is what makes the screen previewable and testable — the
 * content takes a plain [HomeUiState] and emits [HomeEvent]s, so it can be rendered from sample
 * data with no DI graph, no coroutines and no repositories.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val volumeRange by viewModel.volumeRange.collectAsStateWithLifecycle()
    val atRiskTab by viewModel.atRiskTab.collectAsStateWithLifecycle()
    val healthExpanded by viewModel.healthExpanded.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.onEvent(HomeEvent.Refresh) }
        is UiState.Content<HomeUiState> -> HomeContent(
            state = s.data,
            stale = s.stale,
            refreshing = refreshing,
            volumeRange = volumeRange,
            atRiskTab = atRiskTab,
            healthExpanded = healthExpanded,
            onEvent = viewModel::onEvent,
            nav = nav,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    stale: Boolean,
    refreshing: Boolean,
    volumeRange: Int,
    atRiskTab: Int,
    healthExpanded: Boolean,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { onEvent(HomeEvent.Refresh) },
        modifier = modifier,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            TcTopBar(
                title = stringResource(Res.string.home_title),
                statusLine = {
                    TcStatusLine(
                        status = stringResource(Res.string.home_all_operational),
                        detail = state.stats.lastBlock?.let {
                            stringResource(Res.string.home_block_detail, it)
                        }.orEmpty(),
                    )
                },
                actions = { TcOverflowAction { nav.openMore() } },
            )

            TcScreenBody {
                StatTilesRow(state)
                PoolUtilisationCard(state)
                VolumeCard(state, volumeRange, onEvent)
                AtRiskCard(state, atRiskTab, onEvent)
                LiveActivityCard(state, nav)
                BorrowersByTierCard(state)
                ProtocolHealthCard(healthExpanded, onEvent)
            }
        }
    }
}
