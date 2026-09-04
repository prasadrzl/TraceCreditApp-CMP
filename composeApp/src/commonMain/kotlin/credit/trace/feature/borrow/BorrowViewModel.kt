package credit.trace.feature.borrow

import credit.trace.chain.Usdc
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.RateLimit
import credit.trace.domain.model.Reputation
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.TcViewModel
import credit.trace.feature.UiState
import credit.trace.feature.toPlainUnits
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest

data class BorrowUiState(
    val credit: CreditLine,
    val rateLimit: RateLimit,
    val reputation: Reputation,
) {
    val deadlineLabel: String get() = credit.nextDeadlineLabel

    val nextTierNote: String
        get() = reputation.tier.next?.let {
            "Need +${reputation.pointsToNextTier} pts for ${it.label} — a higher limit at a lower rate."
        } ?: "You are at the top tier: the highest limit and the lowest rate the protocol offers."
}

sealed interface BorrowEvent {
    data object Refresh : BorrowEvent
    data class AmountChanged(val text: String) : BorrowEvent
    data class PresetSelected(val index: Int) : BorrowEvent
    data object ToggleTerms : BorrowEvent
}

/**
 * Borrow's amount field is validated here, not in the composable.
 *
 * "Is this amount borrowable?" is a protocol question — it depends on the credit line, the daily
 * rate limit and the tier — and answering it in a `remember` block would put a lending rule inside
 * a layout. The screen renders [validation]; it does not decide it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BorrowViewModel(
    private val loans: LoanRepository,
    private val reputation: ReputationRepository,
    session: SessionRepository,
) : TcViewModel<BorrowUiState>() {

    private val wallet = session.currentWallet().filterNotNull()

    private val _amount = MutableStateFlow("")
    val amount: StateFlow<String> = _amount.asStateFlow()

    private val _termsExpanded = MutableStateFlow(false)
    val termsExpanded: StateFlow<Boolean> = _termsExpanded.asStateFlow()

    override fun source(): Flow<BorrowUiState> = wallet.flatMapLatest { address ->
        combine(
            loans.creditLine(address),
            loans.rateLimit(address),
            reputation.reputation(address),
            ::BorrowUiState,
        )
    }

    fun onEvent(event: BorrowEvent) = when (event) {
        BorrowEvent.Refresh -> refresh()
        is BorrowEvent.AmountChanged -> _amount.value = event.text.filter { it.isDigit() || it == '.' }
        is BorrowEvent.PresetSelected -> _amount.value = presetAmount(event.index)
        BorrowEvent.ToggleTerms -> _termsExpanded.value = !_termsExpanded.value
    }

    /** Null when the amount is fine; the reason it is not, otherwise. */
    fun validate(state: BorrowUiState): String? {
        val entered = _amount.value.toDoubleOrNull() ?: return null
        val requested = Usdc.ofUnits(_amount.value)
        return when {
            entered <= 0.0 -> "Enter an amount above $0"
            state.credit.frozen -> "Your credit line is frozen"
            requested.raw > state.credit.available.raw -> "Above your available credit"
            requested.raw > (state.rateLimit.dailyLimit.raw - state.rateLimit.used.raw) ->
                "Above today's rate limit — resets in ${state.rateLimit.resetsInLabel}"
            else -> null
        }
    }

    /**
     * "Max" resolves against the live credit line, not against a figure typed into the screen —
     * otherwise the chip would go stale the moment a repayment freed up credit.
     */
    private fun presetAmount(index: Int): String = when (index) {
        0 -> "250"
        1 -> "500"
        2 -> "1000"
        else -> (uiState.value as? UiState.Content)?.data?.credit?.available?.toPlainUnits() ?: ""
    }
}
