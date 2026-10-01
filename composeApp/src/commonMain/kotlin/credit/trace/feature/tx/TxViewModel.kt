package credit.trace.feature.tx

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.integer.BigInteger
import credit.trace.chain.Address
import credit.trace.chain.TxBuilder
import credit.trace.chain.TxRequest
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.ScreenState
import credit.trace.wallet.WalletConnector
import credit.trace.wallet.WalletException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Drives a transaction through the connected wallet.
 *
 * Nothing here can succeed without one, so the unhappy paths — no wallet, user rejected, wallet
 * SDK not configured — are the ones that have to read correctly. None of them fabricates a
 * success.
 */
class TxViewModel(
    private val connector: WalletConnector,
    private val builder: TxBuilder,
    private val session: SessionRepository,
) : ViewModel() {

    val sheet = ScreenState<TxSheetState?>(null)

    fun open(state: TxSheetState) {
        sheet.set(state)
    }

    fun dismiss() {
        // A pending signature must not be dismissed out from under the wallet.
        if (sheet.value !is TxSheetState.Pending) sheet.set(null)
    }

    fun confirm(state: TxSheetState) {
        // "Try again" on a failure re-runs the request it failed on.
        val request = when (state) {
            is TxSheetState.Confirm -> state
            is TxSheetState.Failed -> state.request
            else -> null
        } ?: run {
            sheet.set(null)
            return
        }

        viewModelScope.launch {
            val wallet = session.currentWallet().first()
            if (wallet == null) {
                sheet.set(TxSheetState.Failed(TxFailure.NoWallet, request))
                return@launch
            }

            sheet.set(TxSheetState.Pending(request, PendingStep.SIGNING))
            connector.sendTransaction(request.toRequest(wallet, builder))
                .onSuccess { hash -> sheet.set(TxSheetState.Success(request, hash)) }
                .onFailure { error ->
                    val cause = if (error is WalletException) {
                        TxFailure.Wallet(
                            error.error,
                        )
                    } else {
                        TxFailure.Other(error.message)
                    }
                    sheet.set(TxSheetState.Failed(cause, request))
                }
        }
    }
}

private fun TxSheetState.Confirm.toRequest(wallet: Address, builder: TxBuilder): TxRequest = when (this) {
    is TxSheetState.BorrowConfirm -> builder.borrow(wallet, amount)
    is TxSheetState.DepositConfirm -> builder.deposit(wallet, amount)
    is TxSheetState.RepayConfirm -> builder.repay(wallet, BigInteger.parseString(loanId.removePrefix("#"), 10), amount)
    is TxSheetState.WithdrawConfirm ->
        builder.redeem(wallet, BigInteger.parseString(shares.filter { it.isDigit() }.ifEmpty { "0" }, 10))
}
