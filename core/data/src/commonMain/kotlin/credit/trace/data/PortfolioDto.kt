package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * The DB-backed portfolio summary — decimal units, not raw.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `PortfolioDto.kt` to `PortfolioMappers.kt`.
 */
// ── /portfolio ────────────────────────────────────────────────────────────────

/** Loan as the portfolio aggregate sends it: raw amounts, `dueAt` a unix-seconds string. */
@Serializable
data class PortfolioLoanDto(
    val loanId: String,
    val status: String = "",
    val principal: String = "0",
    val accruedInterest: String = "0",
    val dueAt: String = "0",
    val rateBps: Int = 0,
    val createdAt: String = "",
)

@Serializable
data class PortfolioEventDto(
    val id: String = "",
    val signalType: String = "",
    val signalSub: String = "",
    val source: String = "",
    val sourceType: String = "",
    val delta: Int = 0,
    val scoreAfter: Int = 0,
    val txHash: String = "",
    val occurredAt: String = "",
)

@Serializable
data class PortfolioScorePointDto(val date: String = "", val score: Int = 0)

/**
 * The one call that carries most of a wallet's state, DB-backed.
 *
 * Credit and LP figures are decimal units ("100000.00"); the loan amounts nested inside are raw.
 */
@Serializable
data class PortfolioDto(
    val wallet: String = "",
    val score: Int = 0,
    val tier: TierDto = TierDto.None,
    val creditLimit: String = "0",
    val creditUsed: String = "0",
    val creditAvailable: String = "0",
    val interestRateBps: Int = 0,
    val nextTier: String = "",
    val nextTierScore: Int = 0,
    val sbtMinted: Boolean = false,
    val lpDeposited: String = "0",
    val lpCurrentValue: String = "0",
    val lpShares: String = "0",
    val lpSharePrice: String = "0",
    val lpApyBps: Int = 0,
    val lpPoolShareBps: Int = 0,
    val lpInterestEarned: String = "0",
    val activeLoans: List<PortfolioLoanDto> = emptyList(),
    val historicalLoans: List<PortfolioLoanDto> = emptyList(),
    val totalBorrowed: String = "0",
    val totalRepaid: String = "0",
    val recentEvents: List<PortfolioEventDto> = emptyList(),
    val scoreTrend: List<PortfolioScorePointDto> = emptyList(),
)
