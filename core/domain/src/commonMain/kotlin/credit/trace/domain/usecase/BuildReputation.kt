package credit.trace.domain.usecase

import credit.trace.chain.Address
import credit.trace.domain.model.CreditHistory
import credit.trace.domain.model.Reputation
import credit.trace.domain.model.SbtToken
import credit.trace.domain.model.ScoreSignal
import credit.trace.domain.model.Tier
import kotlin.time.Instant

/**
 * Assembles a [Reputation] from the pieces three endpoints return.
 *
 * The arithmetic — what the score was 30 days ago, what it peaked at, what it would be without
 * any signals — was being done inside the repository, where it could not be tested without a
 * running API. It is derivation, not fetching.
 */
class BuildReputation {

    operator fun invoke(
        wallet: Address,
        score: Int,
        tier: Tier,
        /** Score trend, oldest first. */
        trend: List<Int>,
        signals: List<ScoreSignal>,
        /** Every scored delta, used to work back to the base score. */
        deltas: List<Int>,
        sbt: SbtToken,
        history: CreditHistory,
        lastActivityAt: Instant?,
    ) = Reputation(
        wallet = wallet,
        score = score,
        tier = tier,
        // No trend means no change to report, not a change of the whole score.
        change30d = score - (trend.firstOrNull() ?: score),
        peakScore = maxOf(trend.maxOrNull() ?: score, score),
        signalCount = deltas.size,
        baseScore = score - deltas.sum(),
        signals = signals,
        sbt = sbt,
        history = history.copy(lastActivityAt = lastActivityAt),
    )
}
