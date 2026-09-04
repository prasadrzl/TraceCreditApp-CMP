package credit.trace.feature.lend

import credit.trace.domain.model.LpPosition
import credit.trace.domain.model.LpTransaction
import credit.trace.domain.model.PoolStats
import credit.trace.domain.model.VaultTerms
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest

data class LendUiState(
    val position: LpPosition,
    val terms: VaultTerms,
    val stats: PoolStats,
    val transactions: List<LpTransaction>,
    val yieldSeries: List<Pair<Float, Float>>,
)

sealed interface LendEvent {
    data object Refresh : LendEvent
    data class AmountChanged(val text: String) : LendEvent
    data class PresetSelected(val index: Int) : LendEvent
    data class SelectMode(val index: Int) : LendEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class LendViewModel(
    private val lending: LendingRepository,
    private val pool: PoolRepository,
    session: SessionRepository,
) : TcViewModel<LendUiState>() {

    private val wallet = session.currentWallet().filterNotNull()

    private val _amount = MutableStateFlow("")
    val amount: StateFlow<String> = _amount.asStateFlow()

    /** 0 = Deposit, 1 = Withdraw. The two share a form but not a validation rule. */
    private val _mode = MutableStateFlow(0)
    val mode: StateFlow<Int> = _mode.asStateFlow()

    override fun source(): Flow<LendUiState> = wallet.flatMapLatest { address ->
        combine(
            lending.position(address),
            lending.vaultTerms(),
            pool.stats(),
            lending.transactions(address),
            lending.yieldSeries(),
            ::LendUiState,
        )
    }

    fun onEvent(event: LendEvent) = when (event) {
        LendEvent.Refresh -> refresh()
        is LendEvent.AmountChanged -> _amount.value = event.text.filter { it.isDigit() || it == '.' }
        is LendEvent.PresetSelected -> _amount.value = listOf("500", "1000", "5000", "10000")[event.index]
        is LendEvent.SelectMode -> _mode.value = event.index
    }
}
