@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.usecase.SignalInput
import credit.trace.domain.usecase.humanise
import credit.trace.domain.usecase.signalKind
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

// Score history, events, attestations and decay.

fun List<PortfolioScorePointDto>.trendToSeries(): List<SeriesPoint> =
    sortedBy { it.date }.mapIndexed { index, point ->
        SeriesPoint(
            value = point.score.toFloat(),
            emphasis = if (index == lastIndex) PointEmphasis.CURRENT else PointEmphasis.NONE,
        )
    }

fun List<ScoreHistoryItemDto>.toSeries(): List<SeriesPoint> {
    val ordered = sortedBy { it.recordedAt }
    return ordered.mapIndexed { index, item ->
        val delta = item.score - item.previousScore
        SeriesPoint(
            value = item.score.toFloat(),
            emphasis = when {
                index == ordered.lastIndex -> PointEmphasis.CURRENT
                delta < 0 -> PointEmphasis.PENALTY
                delta > 0 -> PointEmphasis.EVENT
                else -> PointEmphasis.NONE
            },
        )
    }
}

fun ScoreEventDto.toScoreEvent(now: Instant = Clock.System.now()) = ScoreEvent(
    title = signalSub.ifBlank { signalType.humanise() },
    detail = listOfNotNull(source.ifBlank { null }, blockNumber?.let { "block $it" })
        .joinToString(" · ").ifBlank { sourceType },
    points = delta,
    resultingScore = scoreAfter,
    agoLabel = occurredAt.parseIso()?.let { agoLabel(now - it) } ?: occurredAt,
    kind = signalKind(signalType, sourceType),
)

/** Adapts score events for [FoldSignals]; the fold itself is a domain rule. */

/** Adapts score events for [FoldSignals]; the fold itself is a domain rule. */
fun List<ScoreEventDto>.toSignalInputs(): List<SignalInput> = map {
    SignalInput(type = it.signalType, label = it.signalSub, sourceType = it.sourceType, delta = it.delta)
}

fun PortfolioEventDto.toActivity(now: Instant = Clock.System.now()) = ActivityItem(
    kind = signalKind(signalType, sourceType).toActivityKind(),
    title = signalSub.ifBlank { signalType.humanise() },
    detail = listOfNotNull(source.ifBlank { null }, "${if (delta >= 0) "+" else ""}$delta pts")
        .joinToString(" · "),
    amountLabel = "${if (delta >= 0) "+" else "−"}${abs(delta)} pts",
    agoLabel = occurredAt.parseIso()?.let { agoLabel(now - it) } ?: occurredAt,
)

private fun SignalKind.toActivityKind(): ActivityKind = when (this) {
    SignalKind.REPAYMENT -> ActivityKind.REPAID
    SignalKind.PENALTY -> ActivityKind.PENALTY
    else -> ActivityKind.ATTESTATION
}

/** Supplied and borrowed as parallel series, in millions so the chart's scale reads. */

fun DecayEntryDto.toDomain(): DecayEntry = DecayEntry(
    signal = signalSub.ifBlank { signalType.humanise() } + source.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty(),
    windowLabel = "${startsAt.parseIso()?.asDate() ?: startsAt.take(10)} \u2192 " +
        "${endsAt.parseIso()?.asDate() ?: endsAt.take(10)} \u00b7 $decayDays d",
    points = delta,
    elapsed = elapsed.toFloat().coerceIn(0f, 1f),
    atRisk = expiringSoon,
    note = if (expiringSoon && delta > 0) "Expires in $daysLeft d — removes ${delta} pts from your score." else null,
)

fun AttestationHistoryDto.toDomain(
    config: AttestationConfigDto?,
    now: Instant = Clock.System.now(),
): List<Attestation> {
    val quorum = config?.requiredQuorum ?: 3
    if (scoreUpdates.isEmpty()) {
        return listOf(Attestation("Protocol internal", "No signals yet", AttestationStatus.ABSENT, 0, quorum))
    }
    val last = scoreUpdates.mapNotNull { it.timestamp.toLongOrNull() }.maxOrNull()
        ?.let { Instant.fromEpochMilliseconds(it) }
    return listOf(
        Attestation(
            source = "Protocol internal",
            detail = last?.let { "Last signal: ${agoLabel(now - it)}" } ?: "No signals yet",
            status = AttestationStatus.ACTIVE,
            attested = scoreUpdates.size.coerceAtMost(quorum),
            quorum = quorum,
        ),
    )
}
