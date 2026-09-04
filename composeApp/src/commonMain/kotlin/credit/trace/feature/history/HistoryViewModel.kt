package credit.trace.feature.history

import credit.trace.chain.Usdc
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LoanState
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** All loans plus the filter applied to them, so the screen renders one list and no predicate. */
data class HistoryUiState(
    val loans: List<Loan>,
    val filter: HistoryFilter,
) {
    val visible: List<Loan> get() = loans.filter(filter::matches)

    val totalBorrowed: Usdc get() = loans.fold(Usdc.ZERO) { acc, l -> Usdc(acc.raw + l.principal.raw) }
    val totalRepaid: Usdc get() = loans.fold(Usdc.ZERO) { acc, l -> Usdc(acc.raw + l.repaid.raw) }
    val averageLoan: Usdc
        get() = if (loans.isEmpty()) Usdc.ZERO else Usdc(totalBorrowed.raw / loans.size)
    val onTime: Int get() = loans.count { it.state == LoanState.REPAID && (it.scoreDelta ?: 0) > 0 }
    val scoreFromLoans: Int get() = loans.sumOf { it.scoreDelta ?: 0 }
}

/**
 * The filter chips, as a type rather than an index.
 *
 * An `Int` here would let the screen and the ViewModel disagree about what "2" means; an enum that
 * carries its own predicate cannot drift, and adding a filter is one line in one place.
 */
enum class HistoryFilter(val label: String) {
    ALL("All") { override fun matches(loan: Loan) = true },
    ACTIVE("Active") { override fun matches(loan: Loan) = loan.state == LoanState.ACTIVE },
    GRACE("Grace") { override fun matches(loan: Loan) = loan.state == LoanState.GRACE },
    REPAID("Repaid") { override fun matches(loan: Loan) = loan.state == LoanState.REPAID },
    DEFAULTED("Defaulted") {
        override fun matches(loan: Loan) =
            loan.state == LoanState.DEFAULTED || loan.state == LoanState.LIQUIDATED
    };

    abstract fun matches(loan: Loan): Boolean
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val loans: LoanRepository,
    private val session: SessionRepository,
) : TcViewModel<HistoryUiState>() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)
    val selectedFilter: StateFlow<HistoryFilter> = filter.asStateFlow()

    override fun source(): Flow<HistoryUiState> =
        session.currentWallet().filterNotNull().flatMapLatest { address ->
            loans.loanHistory(address).map { HistoryUiState(it, filter.value) }
        }

    fun selectFilter(value: HistoryFilter) { filter.value = value }
}
