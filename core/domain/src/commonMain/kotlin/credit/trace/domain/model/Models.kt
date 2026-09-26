package credit.trace.domain.model

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Reputation tier.
 *
 * Lives in domain, not in the design system: the tier ladder is a protocol rule — it decides
 * credit limits and interest rates — and only *happens* to have colours. The design module maps
 * a tier to colours; it does not own what a tier is.
 */
enum class Tier(val protocolName: String, val range: IntRange) {
    BRONZE("Bronze", 0..200),
    SILVER("Silver", 201..400),
    GOLD("Gold", 401..600),
    PLATINUM("Platinum", 601..800),
    DIAMOND("Diamond", 801..1000),
    ;

    /**
     * [protocolName] is the wire format, not display copy.
     *
     * The API groups by these names and `/pool/config` keys its tier table by them, so they are
     * part of the contract and must not be translated. Screens show them as proper nouns, the way
     * a token symbol is shown — that is a deliberate choice, not an un-extracted string.
     */

    val next: Tier? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun of(score: Int): Tier = entries.last { score >= it.range.first }
    }
}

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

data class ScoreSignal(
    val label: String,
    val detail: String,
    val points: Int,
    /** 0f..1f against the largest absolute contribution, so a penalty still reads. */
    val magnitude: Float,
    val kind: SignalKind,
)

enum class SignalKind { REPAYMENT, ATTESTATION, GOVERNANCE, HOLDINGS, STAKE, PENALTY, DECAY, WALLET_AGE }

/**
 * The soulbound token that carries the score.
 *
 * Separate from [Reputation] because it is the *token*, not the number: it has its own id, mint
 * date and guardian stake, and a screen showing the SBT card needs all of that without the signal
 * breakdown coming along.
 */
data class SbtToken(
    val tokenId: String?,
    val mintedAt: Instant?,
    val stake: Usdc,
    val minted: Boolean = tokenId != null || mintedAt != null,
    val frozen: Boolean = false,
    /** Signatures needed to act, out of the guardians who can sign. */
    val guardianThreshold: Int = 3,
    val guardianCount: Int = 5,
    val unlockDelayDays: Int = 30,
)

/** Repayment record — what the credit snapshot reports. */
data class CreditHistory(
    val loansTotal: Int,
    val repaidOnTime: Int,
    val defaults: Int,
    val activeLoans: Int,
    val lastActivityAt: Instant?,
)

data class Reputation(
    val wallet: Address,
    val score: Int,
    val tier: Tier,
    val change30d: Int,
    val peakScore: Int,
    val signalCount: Int,
    val baseScore: Int,
    val signals: List<ScoreSignal>,
    val sbt: SbtToken,
    val history: CreditHistory,
) {
    val pointsToNextTier: Int
        get() = tier.next?.let { (it.range.first - score).coerceAtLeast(0) } ?: 0

    /** How far through the current tier the score sits — drives the gradient rail. */
    val tierProgress: Float
        get() {
            val span = tier.range.last - tier.range.first
            if (span <= 0) return 1f
            return ((score - tier.range.first).toFloat() / span).coerceIn(0f, 1f)
        }

    val netSignalPoints: Int get() = signals.sumOf { it.points }
}

data class PoolStats(
    val tvl: Usdc,
    val borrowed: Usdc,
    val available: Usdc,
    val utilisationBps: Int,
    val kinkBps: Int,
    val capBps: Int,
    val activeBorrowers: Int,
    val totalBorrowers: Int = 0,
    val averageScore: Int,
    val borrowersByTier: Map<Tier, Int>,
    /**
     * Latest indexed block, when it is known.
     *
     * Null against the live API: no REST endpoint reports it, and the socket only carries block
     * numbers on individual events. The dashboard omits the segment rather than printing "#null".
     */
    val lastBlock: String? = null,
) {
    val utilisation: Float get() = utilisationBps / 10_000f
    val belowKink: Boolean get() = utilisationBps < kinkBps

    /**
     * Borrowers ever, never fewer than are borrowing right now.
     *
     * Some deployments omit `totalBorrowers`, and the raw field then defaults to zero — which the
     * dashboard rendered as "1,247 of 0 total". A total below the active count is not a smaller
     * number, it is a missing one.
     */
    val knownTotalBorrowers: Int get() = maxOf(totalBorrowers, activeBorrowers)
}

data class LpPosition(
    val value: Usdc,
    val shares: String,
    val poolSharePercent: Double,
    val netApyBps: Int,
    val dailyYield: Usdc,
    val annualYield: Usdc,
    val pendingYield: Usdc,
    val deposited: Usdc,
)

data class NetPosition(val net: Usdc, val lpValue: Usdc, val debt: Usdc, val yieldEarned: Usdc)

enum class ActivityKind { REPAID, BORROWED, DEPOSITED, WITHDRAWN, LIQUIDATED, ATTESTATION, PENALTY }

/** Something that happened, with the facts a screen needs to describe it. */
data class ActivityItem(
    val kind: ActivityKind,
    val occurredAt: Instant,
    val amount: Usdc? = null,
    val scoreDelta: Int? = null,
    val counterparty: Address? = null,
    /** What the event was about — a loan id, an attestation source. Data, not copy. */
    val reference: String? = null,
    val tier: Tier? = null,
)

data class AtRiskPosition(
    val address: Address,
    val tier: Tier,
    val debt: Usdc,
    val ltvBps: Int,
    val thresholdBps: Int,
    val healthFactor: Double,
) {
    val critical: Boolean get() = healthFactor < 1.0
}

/** A point on a chart, with the emphasis it should carry. */
data class SeriesPoint(val value: Float, val emphasis: PointEmphasis = PointEmphasis.NONE)

enum class PointEmphasis { NONE, EVENT, PENALTY, CURRENT }

// ── Reputation detail ─────────────────────────────────────────────────────────

/** One scored on-chain event, as the score log and the Reputation tab both list it. */
data class ScoreEvent(
    val title: String,
    val detail: String,
    val points: Int,
    val resultingScore: Int,
    val occurredAt: Instant,
    val kind: SignalKind,
)

enum class AttestationStatus { ACTIVE, EXPIRING, ABSENT }

data class Attestation(
    val source: String,
    val lastSignalAt: Instant?,
    val status: AttestationStatus,
    /** Signatures gathered, when the source is quorum-based; null when it is not. */
    val attested: Int?,
    val quorum: Int = 5,
)

/**
 * A signal's points fading out over its window.
 *
 * [elapsed] is 0f..1f through the window — the protocol decays contributions rather than dropping
 * them, so a screen needs both the points and how far through the decay they are.
 */
data class DecayEntry(
    val signal: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val points: Int,
    val elapsed: Float,
    val atRisk: Boolean = false,
) {
    fun daysLeft(now: Instant): Int = (endsAt - now).inWholeDays.toInt().coerceAtLeast(0)
}

// ── Lending detail ────────────────────────────────────────────────────────────

data class LpTransaction(val txHash: String?, val amount: Usdc, val occurredAt: Instant, val inbound: Boolean)

data class VaultTerms(
    /** USDC per share. */
    val sharePrice: Double,
    val grossApyBps: Int,
    val reserveFactorBps: Int,
    val netApyBps: Int,
    val reserveFund: Usdc,
)

// ── Markets ───────────────────────────────────────────────────────────────────

/**
 * Pool depth and score distribution.
 *
 * Kept as one aggregate rather than three repository calls: the three series are rendered on the
 * same screen from the same snapshot, and splitting them invites showing depth from one block
 * beside a distribution from another.
 */
data class MarketDepth(
    /** Score distribution in 50-point buckets, normalised against the tallest. */
    val distribution: List<Float>,
    /** Millions of USDC per snapshot, oldest first. */
    val supplied: List<Float>,
    val borrowed: List<Float>,
    val dates: List<Instant> = emptyList(),
) {
    val latestSupplied: Float? get() = supplied.lastOrNull()
    val latestBorrowed: Float? get() = borrowed.lastOrNull()
}

// ── Liquidations ──────────────────────────────────────────────────────────────

data class Liquidation(
    val loanId: String,
    val borrower: Address,
    val recovered: Usdc,
    val writtenOff: Usdc,
    val txHash: String,
    val occurredAt: Instant,
)

data class LiquidationStats(
    val total: Int,
    val recovered: Usdc,
    val writtenOff: Usdc,
    val last24h: Int,
    /** Where recovered value goes, in percent — pool, reserve, keeper. */
    val recoverySplit: List<RecoveryShare>,
)

/** Where recovered value goes. The destinations are a protocol rule; their wording is not. */
enum class RecoveryDestination { POOL, RESERVE, KEEPER }

data class RecoveryShare(val destination: RecoveryDestination, val percent: Int)

/** A day of borrow/repay volume. Values are 0f..1f against the busiest day. */
data class VolumeBar(val date: Instant, val borrow: Float, val repay: Float)

/** A day of LP yield against borrow volume. Values are 0f..1f against each series' own peak. */
data class YieldBar(val date: Instant, val yieldShare: Float, val borrowShare: Float, val apyBps: Int)

/** What a tier unlocks, from /pool/config. */
data class TierTerms(val tier: Tier, val creditLimit: Usdc, val interestRateBps: Int)

/** How the app picks its palette. SYSTEM follows the OS setting. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }
