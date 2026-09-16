package credit.trace.data.repository

import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.usecase.SignalInput
import credit.trace.domain.usecase.humanise
import credit.trace.domain.usecase.signalKind
import kotlin.time.Instant

// Score history, events, attestations and decay.

fun List<PortfolioScorePointDto>.trendToSeries(): List<SeriesPoint> = sortedBy { it.date }.mapIndexed { index, point ->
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

fun ScoreEventDto.toScoreEvent() = ScoreEvent(
    title = signalSub.ifBlank { signalType.humanise() },
    detail = listOfNotNull(source.ifBlank { null }, blockNumber?.let { "block $it" })
        .joinToString(" · ").ifBlank { sourceType },
    points = delta,
    resultingScore = scoreAfter,
    occurredAt = occurredAt.parseIso() ?: Instant.DISTANT_PAST,
    kind = signalKind(signalType, sourceType),
)

/** Adapts score events for [FoldSignals]; the fold itself is a domain rule. */

/** Adapts score events for [FoldSignals]; the fold itself is a domain rule. */
fun List<ScoreEventDto>.toSignalInputs(): List<SignalInput> = map {
    SignalInput(type = it.signalType, label = it.signalSub, sourceType = it.sourceType, delta = it.delta)
}

fun PortfolioEventDto.toActivity() = ActivityItem(
    kind = signalKind(signalType, sourceType).toActivityKind(),
    occurredAt = occurredAt.parseIso() ?: Instant.DISTANT_PAST,
    scoreDelta = delta,
    reference = source.ifBlank { signalSub.ifBlank { null } },
)

private fun SignalKind.toActivityKind(): ActivityKind = when (this) {
    SignalKind.REPAYMENT -> ActivityKind.REPAID
    SignalKind.PENALTY -> ActivityKind.PENALTY
    else -> ActivityKind.ATTESTATION
}

fun DecayEntryDto.toDomain(): DecayEntry = DecayEntry(
    signal = signalSub.ifBlank {
        signalType.humanise()
    } + source.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty(),
    startsAt = startsAt.parseIso() ?: startsAt.parseDay() ?: Instant.DISTANT_PAST,
    endsAt = endsAt.parseIso() ?: endsAt.parseDay() ?: Instant.DISTANT_PAST,
    points = delta,
    elapsed = elapsed.toFloat().coerceIn(0f, 1f),
    atRisk = expiringSoon,
)

fun AttestationHistoryDto.toDomain(config: AttestationConfigDto?): List<Attestation> {
    val quorum = config?.requiredQuorum ?: 3
    if (scoreUpdates.isEmpty()) {
        return listOf(Attestation("Protocol internal", null, AttestationStatus.ABSENT, 0, quorum))
    }
    val last = scoreUpdates.mapNotNull { it.timestamp.toLongOrNull() }.maxOrNull()
        ?.let { Instant.fromEpochMilliseconds(it) }
    return listOf(
        Attestation(
            source = "Protocol internal",
            lastSignalAt = last,
            status = AttestationStatus.ACTIVE,
            attested = scoreUpdates.size.coerceAtMost(quorum),
            quorum = quorum,
        ),
    )
}
