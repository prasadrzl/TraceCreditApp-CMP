package credit.trace.feature

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.Usdc
import credit.trace.design.TcTone
import credit.trace.domain.model.LoanState
import credit.trace.feature.borrow.BorrowUiState
import credit.trace.feature.borrow.BorrowViewModel
import credit.trace.feature.lend.LendUiState
import credit.trace.feature.lend.LendViewModel
import credit.trace.feature.loandetail.LoanDetailUiState
import credit.trace.feature.loandetail.LoanDetailViewModel
import credit.trace.feature.tx.TxSheetState
import credit.trace.resources.*
import credit.trace.ui.TcStickyAction
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The sticky call-to-action bars.
 *
 * They live in the app scaffold rather than inside each screen — the bar sits outside the scroll
 * area and above the navigation band — but the figures they quote belong to the screen above them.
 * Sharing the screen's ViewModel (Koin returns the same instance for the same key) is what keeps
 * the button's "$500" and the field's "500" from drifting apart, which is exactly what happened
 * when these were hard-coded strings.
 */
@Composable
fun BorrowStickyAction(onOpenSheet: (TxSheetState) -> Unit, viewModel: BorrowViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val content = (state as? UiState.Content<BorrowUiState>)?.data ?: return
    val value = amount.toDoubleOrNull() ?: return
    if (value <= 0.0 || viewModel.validate(content) != null) return

    val interest = value * (content.credit.interestRateBps / 10_000.0) * 30 / 365

    TcStickyAction(
        label = stringResource(Res.string.sticky_borrow, money(value)),
        tone = TcTone.BRAND,
        caption = stringResource(Res.string.sticky_borrow_caption),
        onClick = {
            onOpenSheet(
                TxSheetState.BorrowConfirm(
                    amount = Usdc.ofUnits(amount),
                    interest = Usdc.ofUnits(money(interest).drop(1)),
                    aprBps = content.credit.interestRateBps,
                    deadline = content.credit.nextDeadline,
                    creditBefore = content.credit.available,
                ),
            )
        },
    )
}

@Composable
fun LendStickyAction(onOpenSheet: (TxSheetState) -> Unit, viewModel: LendViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val content = (state as? UiState.Content<LendUiState>)?.data ?: return
    val value = amount.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return

    TcStickyAction(
        label = stringResource(Res.string.sticky_deposit, money(value)),
        tone = TcTone.SUCCESS,
        caption = stringResource(Res.string.sticky_deposit_caption),
        onClick = {
            onOpenSheet(
                TxSheetState.DepositConfirm(
                    amount = Usdc.ofUnits(amount),
                    shares = content.position.shares,
                    netApyBps = content.terms.netApyBps,
                    sharePrice = content.terms.sharePrice,
                    poolSharePercent = content.position.poolSharePercent,
                    lpBefore = content.position.value,
                ),
            )
        },
    )
}

/** A settled loan has nothing to repay, so it gets no action bar at all. */
@Composable
fun RepayStickyAction(
    loanId: String,
    onOpenSheet: (TxSheetState) -> Unit,
    viewModel: LoanDetailViewModel = koinViewModel(key = loanId) { parametersOf(loanId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val content = (state as? UiState.Content<LoanDetailUiState>)?.data ?: return
    val loan = content.loan
    if (loan.isSettled) return

    TcStickyAction(
        label = stringResource(Res.string.sticky_repay, loan.outstanding.money()),
        tone = TcTone.SUCCESS,
        onClick = {
            onOpenSheet(
                TxSheetState.RepayConfirm(
                    amount = loan.outstanding,
                    loanId = loan.id,
                    scoreDelta = loan.scoreDelta ?: 22,
                    principal = loan.principal,
                    interest = loan.accruedInterest,
                    onTime = loan.state == LoanState.ACTIVE,
                    scoreBefore = content.reputation.score,
                ),
            )
        },
    )
}
