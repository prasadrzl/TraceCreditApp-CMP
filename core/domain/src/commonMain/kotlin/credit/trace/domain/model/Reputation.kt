package credit.trace.domain.model

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import kotlin.time.Instant

// The score, the token that carries it, and the signals behind it.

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
