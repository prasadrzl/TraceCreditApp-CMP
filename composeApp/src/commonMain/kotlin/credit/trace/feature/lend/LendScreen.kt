package credit.trace.feature.lend

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.ChainEnv
import credit.trace.design.*
import credit.trace.feature.UiState
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcBarChip
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcTopBar
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Lend — money in, so every action colour is green.
 *
 * Violet appears only where it still means borrowing: the borrow-volume bars and the current
 * borrow APR. That split is load-bearing and easy to lose when components are shared with Borrow,
 * which is why [TcTone] is passed explicitly at every call site here rather than defaulted.
 */
@Composable
fun LendScreen(
    modifier: Modifier = Modifier,
    nav: ScreenNav = ScreenNav(),
    viewModel: LendViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.onEvent(LendEvent.Refresh) }
        is UiState.Content<LendUiState> ->
            LendContent(s.data, amount, mode, viewModel::onEvent, nav, modifier)
    }
}

@Composable
fun LendContent(
    state: LendUiState,
    amount: String,
    mode: Int,
    onEvent: (LendEvent) -> Unit,
    nav: ScreenNav = ScreenNav(),
    modifier: Modifier = Modifier,
) {
    val form = LendForm(
        amount = amount,
        amountValue = amount.toDoubleOrNull() ?: 0.0,
        preset = lendPresets.indexOf(amount),
        depositing = mode == 0,
    )

    val chain = koinInject<ChainEnv>()
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcTopBar(
            title = stringResource(Res.string.lend_title),
            subtitle = stringResource(Res.string.lend_subtitle),
            // Tinted for the dark band — successSubtle is a light-ground colour and vanishes here.
            actions = { TcBarChip(stringResource(Res.string.lend_vault_chip, chain.label)) },
        )

        TcScreenBody {
            LpPositionHero(state)
            DepositWithdrawCard(state, form, onEvent)
            ApyBreakdownCard(state)
            PoolUtilisationCard(state)
            YieldAndVolumeCard(state)
            TransactionHistoryCard(state, form, nav)
        }
    }
}
