package credit.trace.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.*
import credit.trace.feature.TcLoanRow
import credit.trace.feature.UiState
import credit.trace.feature.signedPoints
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.whole
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatStrip
import org.koin.compose.viewmodel.koinViewModel

/**
 * History — the full loan record.
 *
 * The web table becomes a card list; the filter row pins under the app bar. This is the only list
 * in the app that grows without bound, so it is the first candidate for paging — the trailing
 * skeleton row stands in for that.
 */
@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenLoan: (String) -> Unit = {},
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.refresh() }
        is UiState.Content<HistoryUiState> ->
            HistoryContent(s.data, viewModel::selectFilter, onBack, onOpenLoan, modifier)
    }
}

@Composable
fun HistoryContent(
    state: HistoryUiState,
    onFilter: (HistoryFilter) -> Unit,
    onBack: () -> Unit = {},
    onOpenLoan: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(title = "History", subtitle = "Your complete loan record", onBack = onBack)
        TcStatStrip(
            listOf(
                "Total borrowed" to state.totalBorrowed.whole(),
                "Total repaid" to state.totalRepaid.whole(),
                "On-time" to "${state.onTime} of ${state.loans.size}",
                "Avg loan" to state.averageLoan.whole(),
                "Score from loans" to state.scoreFromLoans.signedPoints(),
            ),
        )
        TcGap(12.dp)
        TcFilterChipRow(
            HistoryFilter.entries.map { it.label },
            HistoryFilter.entries.indexOf(state.filter),
            { onFilter(HistoryFilter.entries[it]) },
            modifier = Modifier.padding(horizontal = Tc.dimens.gutter),
        )
        TcGap(12.dp)

        TcScreenBody {
            if (state.visible.isEmpty()) {
                TcCard {
                    TcEmptyState(
                        icon = "\u2630",
                        title = "No ${state.filter.label.lowercase()} loans",
                        body = "You've never defaulted on a loan. Keep it that way.",
                        action = { TcSectionLink("Clear filter") { onFilter(HistoryFilter.ALL) } },
                    )
                }
            } else {
                state.visible.forEach { loan ->
                    TcLoanRow(loan, onClick = { onOpenLoan(loan.id) })
                }
                // Paging placeholder — geometry-matched, never a spinner.
                TcCard {
                    TcSkeleton(width = 78.dp, height = 13.dp)
                    TcGap(11.dp)
                    TcSkeleton(width = 150.dp, height = 10.dp)
                    TcGap(11.dp)
                    TcSkeleton(height = 4.dp)
                }
            }
        }
    }
}
