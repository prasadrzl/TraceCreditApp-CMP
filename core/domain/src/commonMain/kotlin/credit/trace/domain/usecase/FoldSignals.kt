package credit.trace.domain.usecase

import credit.trace.domain.model.ScoreSignal
import credit.trace.domain.model.SignalKind
import kotlin.math.abs

/** One scored event, as the API reports it. */
data class SignalInput(
    val type: String,
    val label: String,
    val sourceType: String,
    val delta: Int,
)

/**
 * Folds the event log into the signal breakdown.
 *
 * The score engine records individual updates, not a running breakdown, so the breakdown is
 * derived. Magnitude is each group's share of the largest absolute contribution, which is what
 * the bars are drawn against.
 */
class FoldSignals {

    operator fun invoke(events: List<SignalInput>): List<ScoreSignal> {
        val grouped = events.groupBy { it.type }
            .map { (type, group) -> Triple(type, group.sumOf { it.delta }, group) }
            .filter { (_, points, _) -> points != 0 }
            .sortedByDescending { (_, points, _) -> abs(points) }

        val largest = grouped.maxOfOrNull { (_, points, _) -> abs(points) }?.toFloat() ?: 1f

        return grouped.map { (type, points, group) ->
            val count = group.size
            ScoreSignal(
                label = group.first().label.ifBlank { type.humanise() } +
                    if (count > 1) " (×$count)" else "",
                detail = "$count signal${if (count == 1) "" else "s"}",
                points = points,
                magnitude = if (largest == 0f) 0f else abs(points) / largest,
                kind = signalKind(type, group.first().sourceType),
            )
        }
    }
}

/** Penalties first: LATE_REPAYMENT contains "repayment" and would otherwise read as one. */
fun signalKind(type: String, sourceType: String = ""): SignalKind {
    val s = "$type $sourceType"
    return when {
        s.contains("penalt", true) || s.contains("late", true) || s.contains("default", true) -> SignalKind.PENALTY
        s.contains("decay", true) || s.contains("inactiv", true) -> SignalKind.DECAY
        s.contains("repay", true) || s.contains("loan", true) -> SignalKind.REPAYMENT
        s.contains("attest", true) || s.contains("eas", true) -> SignalKind.ATTESTATION
        s.contains("dao", true) || s.contains("govern", true) || s.contains("vote", true) -> SignalKind.GOVERNANCE
        s.contains("hold", true) || s.contains("balance", true) -> SignalKind.HOLDINGS
        s.contains("stake", true) || s.contains("sbt", true) -> SignalKind.STAKE
        s.contains("age", true) -> SignalKind.WALLET_AGE
        else -> SignalKind.ATTESTATION
    }
}

/** `LATE_REPAYMENT` to `Late repayment`. */
fun String.humanise(): String =
    replace('_', ' ').replace('-', ' ').trim().lowercase().replaceFirstChar { it.uppercase() }
