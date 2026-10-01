package credit.trace.feature.portfolio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.feature.UiState
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.title
import credit.trace.nav.ScreenNav
import credit.trace.nav.TopLevelTab
import credit.trace.resources.*
import credit.trace.ui.TcBarButton
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Portfolio — the user's complete position.
 *
 * The grace-period alert is the loudest element on the screen by design, and on mobile it should
 * also fire a local notification scheduled off the loan deadline. That is the one capability the
 * web app structurally cannot have, and the strongest argument for this app existing; the banner
 * here is the in-app half of it.
 */
@Composable
fun PortfolioScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: PortfolioViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.onEvent(PortfolioEvent.Refresh) }
        is UiState.Content<PortfolioUiState> -> PortfolioContent(s.data, nav, modifier)
    }
}

@Composable
fun PortfolioContent(state: PortfolioUiState, nav: ScreenNav = ScreenNav(), modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = stringResource(Res.string.portfolio_title),
            subtitle = stringResource(Res.string.portfolio_subtitle),
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    TcBarButton(stringResource(Res.string.label_borrow), filled = false) {
                        nav.toTab(TopLevelTab.BORROW)
                    }
                    TcBarButton(stringResource(Res.string.label_deposit), filled = true) { nav.toTab(TopLevelTab.LEND) }
                }
            },
        )

        TcScreenBody {
            NetPositionCard(state, nav)
            StatChipRow(state, nav)
            GraceAlert(state, nav)
            BorrowPositionsCard(state, nav)
            NetPositionChartCard(state, nav)
            LpPositionCard(state, nav)
            ReputationSnapshotCard(state, nav)
            RecentActivityCard(state, nav)
        }
    }
}
