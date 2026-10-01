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
import credit.trace.resources.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatStrip
import org.jetbrains.compose.resources.stringResource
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
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.refresh() }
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
        TcDetailBar(
            title = stringResource(Res.string.history_title),
            subtitle = stringResource(Res.string.history_subtitle),
            onBack = onBack,
        )
        TcStatStrip(
            listOf(
                stringResource(Res.string.home_total_borrowed) to state.totalBorrowed.whole(),
                stringResource(Res.string.history_total_repaid) to state.totalRepaid.whole(),
                stringResource(Res.string.history_on_time) to
                    stringResource(Res.string.history_on_time_of, state.onTime, state.loans.size),
                stringResource(Res.string.history_avg_loan) to state.averageLoan.whole(),
                stringResource(Res.string.history_score_from_loans) to state.scoreFromLoans.signedPoints(),
            ),
        )
        TcGap(Tc.dimens.cardGap)
        TcFilterChipRow(
            HistoryFilter.entries.map { it.label() },
            HistoryFilter.entries.indexOf(state.filter),
            { onFilter(HistoryFilter.entries[it]) },
            modifier = Modifier.padding(horizontal = Tc.dimens.gutter),
        )
        TcGap(Tc.dimens.cardGap)

        TcScreenBody {
            if (state.visible.isEmpty()) {
                TcCard {
                    TcEmptyState(
                        icon = "\u2630",
                        title = stringResource(Res.string.history_empty_title, state.filter.label().lowercase()),
                        body = stringResource(Res.string.history_empty_body),
                        action = {
                            TcSectionLink(stringResource(Res.string.history_clear_filter)) {
                                onFilter(HistoryFilter.ALL)
                            }
                        },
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

@Composable
private fun HistoryFilter.label(): String = stringResource(
    when (this) {
        HistoryFilter.ALL -> Res.string.history_filter_all
        HistoryFilter.ACTIVE -> Res.string.loan_state_active
        HistoryFilter.GRACE -> Res.string.loan_step_grace
        HistoryFilter.REPAID -> Res.string.loan_state_repaid
        HistoryFilter.DEFAULTED -> Res.string.loan_state_defaulted
    },
)
