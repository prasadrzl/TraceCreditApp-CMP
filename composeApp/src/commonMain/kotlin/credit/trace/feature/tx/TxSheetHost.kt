package credit.trace.feature.tx

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

/**
 * Single host for the transaction sheet, driven by one nullable state.
 *
 * Ports the shape of `tx-modal-provider.tsx`: every CTA in the app writes to one place rather than
 * each screen owning its own dialog. The scrim ignores taps while a transaction is in flight —
 * the user is away in their wallet and dismissing would strand a pending signature.
 */
@Composable
fun TxSheetHost(state: MutableState<TxSheetState?>) {
    val current = state.value ?: return
    val dismissable = current !is TxSheetState.Pending

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80141311))
            .then(if (dismissable) Modifier.clickable { state.value = null } else Modifier),
        contentAlignment = Alignment.BottomCenter,
    ) {
        TxSheet(
            state = current,
            onConfirm = { state.value = advance(current) },
            onDismiss = { state.value = null },
        )
    }

    // Mock progression so the pending → success path is walkable before the wallet exists.
    // Replace with WalletConnector.sendTransaction + receipt polling in Phase 5.
    if (current is TxSheetState.Pending) {
        LaunchedEffect(current.step) {
            delay(1_400)
            state.value = when (current.step) {
                PendingStep.SIGNING -> current.copy(step = PendingStep.SUBMITTED)
                PendingStep.SUBMITTED -> current.copy(step = PendingStep.CONFIRMING)
                PendingStep.CONFIRMING -> current.success
            }
        }
    }
}

/** Confirm sheets move to pending; terminal sheets close. */
private fun advance(state: TxSheetState): TxSheetState? = when (state) {
    is TxSheetState.BorrowConfirm -> TxSheetState.Pending(
        "Borrowing ${state.amount}", DEMO_HASH, PendingStep.SIGNING,
        TxSheetState.Success(
            title = "Borrow complete",
            detail = "${state.amount} sent to your wallet",
            scoreDelta = null,
            txHash = DEMO_HASH,
        ),
    )
    is TxSheetState.DepositConfirm -> TxSheetState.Pending(
        "Depositing ${state.amount}", DEMO_HASH, PendingStep.SIGNING,
        TxSheetState.Success(
            title = "Deposit complete",
            detail = "${state.shares} LP shares received",
            scoreDelta = null,
            txHash = DEMO_HASH,
        ),
    )
    is TxSheetState.RepayConfirm -> TxSheetState.Pending(
        "Repaying ${state.amount}", DEMO_HASH, PendingStep.SIGNING,
        TxSheetState.Success(
            title = "Repayment complete",
            detail = "Loan ${state.loanId} closed",
            scoreDelta = state.scoreDelta,
            txHash = DEMO_HASH,
        ),
    )
    is TxSheetState.WithdrawConfirm -> TxSheetState.Pending(
        "Withdrawing ${state.amount}", DEMO_HASH, PendingStep.SIGNING,
        TxSheetState.Success(
            title = "Withdrawal complete",
            detail = "${state.amount} returned to your wallet",
            scoreDelta = null,
            txHash = DEMO_HASH,
        ),
    )
    is TxSheetState.Failed -> null
    else -> null
}

private const val DEMO_HASH = "0x8d41…b2e7"

/** Convenience holder so `App` can create the state in one line. */
@Composable
fun rememberTxSheetState() = remember { mutableStateOf<TxSheetState?>(null) }
