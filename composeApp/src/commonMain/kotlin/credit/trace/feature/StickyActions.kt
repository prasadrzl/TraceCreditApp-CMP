package credit.trace.feature

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.TcTone
import credit.trace.domain.model.LoanState
import credit.trace.feature.borrow.BorrowUiState
import credit.trace.feature.borrow.BorrowViewModel
import credit.trace.feature.lend.LendUiState
import credit.trace.feature.lend.LendViewModel
import credit.trace.feature.loandetail.LoanDetailUiState
import credit.trace.feature.loandetail.LoanDetailViewModel
import credit.trace.feature.tx.TxSheetState
import credit.trace.ui.TcStickyAction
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
fun BorrowStickyAction(
    onOpenSheet: (TxSheetState) -> Unit,
    viewModel: BorrowViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val content = (state as? UiState.Content<BorrowUiState>)?.data ?: return
    val value = amount.toDoubleOrNull() ?: return
    if (value <= 0.0 || viewModel.validate(content) != null) return

    val interest = value * (content.credit.interestRateBps / 10_000.0) * 30 / 365
    val remaining = content.credit.available.toDollars() - value

    TcStickyAction(
        label = "Borrow ${money(value)} USDC",
        tone = TcTone.BRAND,
        caption = "SBT verified · whitelist checked · rate limit checked",
        onClick = {
            onOpenSheet(
                TxSheetState.BorrowConfirm(
                    amount = money(value) + " USDC",
                    interest = money(interest),
                    total = money(value + interest),
                    aprLabel = content.credit.interestRateBps.bpsPercent(),
                    deadline = content.deadlineLabel,
                    creditBefore = content.credit.available.whole(),
                    creditAfter = money(remaining),
                ),
            )
        },
    )
}

@Composable
fun LendStickyAction(
    onOpenSheet: (TxSheetState) -> Unit,
    viewModel: LendViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val content = (state as? UiState.Content<LendUiState>)?.data ?: return
    val value = amount.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return

    TcStickyAction(
        label = "Deposit ${money(value)} USDC",
        tone = TcTone.SUCCESS,
        caption = "ERC-4626 vault · no lock-up · withdraw anytime",
        onClick = {
            onOpenSheet(
                TxSheetState.DepositConfirm(
                    amount = money(value) + " USDC",
                    shares = content.position.shares,
                    annualYield = money(value * content.terms.netApyBps / 10_000.0),
                    sharePrice = content.terms.sharePrice,
                    poolShareAfter = "${content.position.poolSharePercent}%",
                    lpBefore = content.position.value.whole(),
                    lpAfter = money(content.position.value.toDollars() + value),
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
        label = "Repay ${loan.outstanding.money()}",
        tone = TcTone.SUCCESS,
        onClick = {
            onOpenSheet(
                TxSheetState.RepayConfirm(
                    amount = loan.outstanding.money() + " USDC",
                    loanId = loan.id,
                    scoreDelta = loan.scoreDelta ?: 22,
                    principal = loan.principal.whole(),
                    interest = loan.accruedInterest.money(),
                    onTime = loan.state == LoanState.ACTIVE,
                    scoreBefore = 590,
                    creditRestored = loan.principal.whole(),
                ),
            )
        },
    )
}
