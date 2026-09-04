package credit.trace.feature.loandetail

import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.Loan
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

data class LoanDetailUiState(
    val loan: Loan,
    val credit: CreditLine,
) {
    val tierProgress: Float get() = credit.usedFraction

    /** Why the projected score change is what it is — stated, not left as a bare number. */
    val scoreNote: String
        get() = when {
            loan.needsAttention -> "Default penalty · 12-month credit freeze"
            loan.isSettled -> "Awarded on repayment"
            else -> "Log-scaled · awarded when the loan closes on time"
        }
}

/**
 * Keyed on the loan id it was navigated with.
 *
 * The screen used to hard-code #42's figures whatever loan opened it — the title said #39 while
 * the principal said $2,400. Taking the id as a constructor parameter makes that structural: there
 * is no path through this class that renders a loan other than the one asked for.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoanDetailViewModel(
    private val loanId: String,
    private val loans: LoanRepository,
    private val session: SessionRepository,
) : TcViewModel<LoanDetailUiState>() {

    override fun source(): Flow<LoanDetailUiState> =
        session.currentWallet().filterNotNull().flatMapLatest { address ->
            combine(
                loans.loan(loanId).map { it ?: error("Loan $loanId not found") },
                loans.creditLine(address),
                ::LoanDetailUiState,
            )
        }
}
