package credit.trace.feature.loandetail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.ChainEnv
import credit.trace.design.*
import credit.trace.feature.UiState
import credit.trace.feature.label
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.tone
import credit.trace.resources.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Loan detail — pushed from History and Portfolio, so a back chevron rather than a tab.
 *
 * Repay lives in a bottom sheet behind a sticky bar rather than inline, which keeps the amount
 * field off-screen until it is wanted and leaves the accrual figures as the focus.
 */
@Composable
fun LoanDetailScreen(
    loanId: String = "#42",
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    // Keyed on the id, so navigating to a different loan gets a different ViewModel rather than
    // a stale one that happens to still be in scope.
    viewModel: LoanDetailViewModel = koinViewModel(key = loanId) { parametersOf(loanId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.refresh() }
        is UiState.Content<LoanDetailUiState> -> LoanDetailContent(s.data, onBack, modifier)
    }
}

@Composable
fun LoanDetailContent(state: LoanDetailUiState, onBack: () -> Unit = {}, modifier: Modifier = Modifier) {
    val loan = state.loan
    val accrual = loan.accrual

    val chain = koinInject<ChainEnv>()
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = stringResource(Res.string.loan_title, loan.id),
            onBack = onBack,
            chip = { TcStateChip(loan.state.label(), loan.state.tone()) },
        )

        TcScreenBody {
            FactsCard(loan, chain.label)
            LifecycleCard(loan)
            InterestAccrualCard(loan, state)
            LoanSummaryCard(loan, state, chain.label)
            ScoreImpactCard(loan, state)
            RepaymentHistoryCard(loan)
        }
    }
}
