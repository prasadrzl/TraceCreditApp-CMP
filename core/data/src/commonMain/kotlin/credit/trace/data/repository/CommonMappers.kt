package credit.trace.data.repository

import credit.trace.data.*
import credit.trace.domain.model.*

// Enum conversions used across the other mapper files.

fun TierDto.toDomain(): Tier = when (this) {
    TierDto.None, TierDto.Bronze -> Tier.BRONZE
    TierDto.Silver -> Tier.SILVER
    TierDto.Gold -> Tier.GOLD
    TierDto.Platinum -> Tier.PLATINUM
    TierDto.Diamond -> Tier.DIAMOND
}

/** written_off maps to LIQUIDATED: one outcome to a borrower, and the UI treats them alike. */

/** written_off maps to LIQUIDATED: one outcome to a borrower, and the UI treats them alike. */
fun String.toLoanState(): LoanState = when (lowercase().replace('-', '_')) {
    "active" -> LoanState.ACTIVE
    "grace_period", "grace" -> LoanState.GRACE
    "repaid" -> LoanState.REPAID
    "defaulted" -> LoanState.DEFAULTED
    "written_off", "liquidated" -> LoanState.LIQUIDATED
    else -> LoanState.ACTIVE
}
