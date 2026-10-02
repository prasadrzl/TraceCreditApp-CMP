package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Loans as the chain reports them.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `LoanDto.kt` to `LoanMappers.kt`.
 */
// ── /positions ────────────────────────────────────────────────────────────────

/** `/positions/:wallet` returns a bare array of these. Amounts are raw 6-decimal. */
@Serializable
data class LoanDto(
    val loanId: String,
    val borrower: String = "",
    val principal: String = "0",
    val accruedInterest: String = "0",
    val totalOwed: String = "0",
    val rateBps: Int = 0,
    val startTime: Long = 0,
    val dueTime: Long = 0,
    /** "active" | "grace_period" | "repaid" | "defaulted" | "written_off" */
    val status: String = "",
    val isOverdue: Boolean = false,
)

/** `/positions/snapshots/:wallet` — a loan with when it was opened. Raw amounts. */
@Serializable
data class LoanSnapshotDto(
    val loanId: String,
    val principal: String = "0",
    val accruedInterest: String = "0",
    val dueAt: String = "0",
    val status: String = "",
    val createdAt: String = "",
)
