package credit.trace.domain.model

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import kotlin.time.Duration
import kotlin.time.Instant

// Borrowing: a loan, its accrual, and the credit it draws on.

enum class LoanState { ACTIVE, GRACE, REPAID, DEFAULTED, LIQUIDATED }

/**
 * Per-block interest accrual.
 *
 * Split off [Loan] because only the detail screen needs it: a list of loans should not have to
 * carry block counts and daily rates it will never draw.
 */
data class LoanAccrual(
    val dailyRate: Usdc,
    val projectedTotal: Usdc,
    val blocksElapsed: Long?,
    val aprBps: Int,
    val gracePeriodDays: Int = 7,
)

data class Loan(
    val id: String,
    val state: LoanState,
    val principal: Usdc,
    val accruedInterest: Usdc,
    val repaid: Usdc,
    val tier: Tier,
    val interestRateBps: Int,
    val deadline: Instant,
    val openedAt: Instant? = null,
    val scoreDelta: Int? = null,
    val openTxHash: String? = null,
    val borrower: Address? = null,
    val accrual: LoanAccrual? = null,
) {
    val outstanding: Usdc get() = Usdc(principal.raw + accruedInterest.raw - repaid.raw)

    /** Time to the deadline; negative once overdue. Null for a settled loan. */
    fun remaining(now: Instant): Duration? = if (isSettled) null else deadline - now

    /** 0f..1f through the term, when the open date is known. */
    fun elapsedFraction(now: Instant): Float? {
        val opened = openedAt ?: return null
        val term = deadline - opened
        if (term <= Duration.ZERO) return null
        return ((now - opened) / term).toFloat().coerceIn(0f, 1f)
    }

    /** 0f..1f — what the repaid rail shows. */
    val repaidFraction: Float
        get() {
            val total = principal.raw
            if (total.isZero()) return 0f
            return (repaid.raw.doubleValue(false) / total.doubleValue(false)).toFloat().coerceIn(0f, 1f)
        }

    val isSettled: Boolean get() = state == LoanState.REPAID || state == LoanState.LIQUIDATED
    val needsAttention: Boolean get() = state == LoanState.GRACE || state == LoanState.DEFAULTED
}

data class CreditLine(
    val limit: Usdc,
    val used: Usdc,
    val available: Usdc,
    val interestRateBps: Int,
    val tier: Tier,
    val frozen: Boolean = false,
    val limitIncreaseDays: Int = 0,
    val termDays: Int = 30,
    /** Deadline a loan opened now would carry — the protocol's term applied to today. */
    val nextDeadline: Instant? = null,
) {
    /** 0f..1f, for the credit rail. */
    val usedFraction: Float
        get() {
            if (limit.raw.isZero()) return 0f
            return (used.raw.doubleValue(false) / limit.raw.doubleValue(false)).toFloat().coerceIn(0f, 1f)
        }
}

data class RateLimit(val used: Usdc, val dailyLimit: Usdc, val resetsAt: Instant? = null) {
    val usedFraction: Float
        get() {
            if (dailyLimit.raw.isZero()) return 0f
            return (used.raw.doubleValue(false) / dailyLimit.raw.doubleValue(false)).toFloat().coerceIn(0f, 1f)
        }

    val remaining: Usdc get() = Usdc(dailyLimit.raw - used.raw)
}
