package credit.trace.feature.tx

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.integer.BigInteger
import credit.trace.chain.Address
import credit.trace.chain.TxBuilder
import credit.trace.chain.TxRequest
import credit.trace.chain.Usdc
import credit.trace.domain.repository.SessionRepository
import credit.trace.wallet.WalletConnector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _sheet = MutableStateFlow<TxSheetState?>(null)
    val sheet: StateFlow<TxSheetState?> = _sheet.asStateFlow()

    fun open(state: TxSheetState) {
        _sheet.value = state
    }

    fun dismiss() {
        // A pending signature must not be dismissed out from under the wallet.
        if (_sheet.value !is TxSheetState.Pending) _sheet.value = null
    }

    fun confirm(state: TxSheetState) {
        viewModelScope.launch {
            val wallet = session.currentWallet().first()
            if (wallet == null) {
                _sheet.value = TxSheetState.Failed("Connect a wallet before sending a transaction.")
                return@launch
            }

            val request = state.toRequest(wallet, builder)
            if (request == null) {
                _sheet.value = null
                return@launch
            }

            _sheet.value = state.toPending() ?: return@launch
            connector.sendTransaction(request)
                .onSuccess { hash ->
                    _sheet.value = state.toSuccess(hash.value)
                }
                .onFailure { error ->
                    _sheet.value = TxSheetState.Failed(error.message ?: "The wallet rejected the request.")
                }
        }
    }
}

private fun TxSheetState.toRequest(wallet: Address, builder: TxBuilder): TxRequest? = when (this) {
    is TxSheetState.BorrowConfirm -> builder.borrow(wallet, amount.toUsdc())
    is TxSheetState.DepositConfirm -> builder.deposit(wallet, amount.toUsdc())
    is TxSheetState.RepayConfirm ->
        builder.repay(wallet, BigInteger.parseString(loanId.removePrefix("#"), 10), amount.toUsdc())
    is TxSheetState.WithdrawConfirm ->
        builder.redeem(wallet, BigInteger.parseString(shares.filter { it.isDigit() }.ifEmpty { "0" }, 10))
    else -> null
}

private fun TxSheetState.toPending(): TxSheetState.Pending? = when (this) {
    is TxSheetState.BorrowConfirm -> pending("Borrowing $amount")
    is TxSheetState.DepositConfirm -> pending("Depositing $amount")
    is TxSheetState.RepayConfirm -> pending("Repaying $amount")
    is TxSheetState.WithdrawConfirm -> pending("Withdrawing $amount")
    else -> null
}

private fun TxSheetState.pending(label: String) = TxSheetState.Pending(label, "—", PendingStep.SIGNING, toSuccess("—"))

private fun TxSheetState.toSuccess(hash: String): TxSheetState.Success = when (this) {
    is TxSheetState.BorrowConfirm ->
        TxSheetState.Success("Borrow complete", "$amount sent to your wallet", null, hash)
    is TxSheetState.DepositConfirm ->
        TxSheetState.Success("Deposit complete", "$shares LP shares received", null, hash)
    is TxSheetState.RepayConfirm ->
        TxSheetState.Success("Repayment complete", "Loan $loanId closed", scoreDelta, hash)
    is TxSheetState.WithdrawConfirm ->
        TxSheetState.Success("Withdrawal complete", "$amount returned to your wallet", null, hash)
    else -> TxSheetState.Success("Complete", "", null, hash)
}

/** "$2,423.04 USDC" back to an exact amount. */
private fun String.toUsdc(): Usdc =
    Usdc.ofUnits(removePrefix("$").removeSuffix(" USDC").replace(",", "").trim().ifEmpty { "0" })
