package credit.trace.domain.usecase

import credit.trace.chain.Usdc
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.RateLimit

/** Why an amount cannot be borrowed. The wording belongs to the UI, not to the rule. */
sealed interface BorrowRejection {
    data object ZeroOrLess : BorrowRejection
    data object CreditFrozen : BorrowRejection
    data class AboveCredit(val available: Usdc) : BorrowRejection
    data class AboveRateLimit(val remaining: Usdc, val resetsInLabel: String) : BorrowRejection
}

/**
 * Whether an amount can be borrowed right now.
 *
 * A lending rule, so it lives in domain rather than in the Borrow screen: the sticky action bar
 * and the form both have to agree, and the rule has to be testable without Compose.
 */
class ValidateBorrowAmount {

    /** Null when the amount is fine, or when nothing usable has been typed yet. */
    operator fun invoke(amount: String, credit: CreditLine, rateLimit: RateLimit): BorrowRejection? {
        val entered = amount.toDoubleOrNull() ?: return null
        val requested = runCatching { Usdc.ofUnits(amount) }.getOrNull() ?: return null
        val remainingToday = Usdc(rateLimit.dailyLimit.raw - rateLimit.used.raw)

        return when {
            entered <= 0.0 -> BorrowRejection.ZeroOrLess
            credit.frozen -> BorrowRejection.CreditFrozen
            requested > credit.available -> BorrowRejection.AboveCredit(credit.available)
            requested > remainingToday ->
                BorrowRejection.AboveRateLimit(remainingToday, rateLimit.resetsInLabel)
            else -> null
        }
    }
}
