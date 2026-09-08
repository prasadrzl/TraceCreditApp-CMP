@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.BorrowEventDto
import credit.trace.data.CreditLineDto
import credit.trace.data.LiquidationRecordDto
import credit.trace.data.LiquidationStatsDto
import credit.trace.data.LoanDto
import credit.trace.data.LoanStateDto
import credit.trace.data.PoolConfigDto
import credit.trace.data.ProtocolStatsDto
import credit.trace.data.RateLimitStatusDto
import credit.trace.data.ScoreBucketDto
import credit.trace.data.ScoreHistoryItemDto
import credit.trace.data.TierDto
import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.ActivityKind
import credit.trace.domain.model.Liquidation
import credit.trace.domain.model.LiquidationStats
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LoanState
import credit.trace.domain.model.PointEmphasis
import credit.trace.domain.model.PoolStats
import credit.trace.domain.model.RateLimit
import credit.trace.domain.model.ScoreEvent
import credit.trace.domain.model.ScoreSignal
import credit.trace.domain.model.SeriesPoint
import credit.trace.domain.model.SignalKind
import credit.trace.domain.model.Tier
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** DTO to domain. Raw 6-decimal amount strings become [Usdc] here and nowhere else. */

// ── Enums ─────────────────────────────────────────────────────────────────────

fun TierDto.toDomain(): Tier = when (this) {
    TierDto.Bronze -> Tier.BRONZE
    TierDto.Silver -> Tier.SILVER
    TierDto.Gold -> Tier.GOLD
    TierDto.Platinum -> Tier.PLATINUM
    TierDto.Diamond -> Tier.DIAMOND
}

/** WrittenOff maps to LIQUIDATED: one outcome to a borrower, and the UI treats them alike. */
fun LoanStateDto.toDomain(): LoanState = when (this) {
    LoanStateDto.Active -> LoanState.ACTIVE
    LoanStateDto.GracePeriod -> LoanState.GRACE
    LoanStateDto.Repaid -> LoanState.REPAID
    LoanStateDto.Defaulted -> LoanState.DEFAULTED
    LoanStateDto.WrittenOff -> LoanState.LIQUIDATED
}

// ── Loans ─────────────────────────────────────────────────────────────────────

fun LoanDto.toDomain(now: Instant = Clock.System.now()): Loan {
    val state = stateLabel.toDomain()
    val deadlineAt = Instant.fromEpochSeconds(deadline)
    val rateBps = interestRateBps.toIntOrNull() ?: 0

    return Loan(
        id = if (loanId.startsWith("#")) loanId else "#$loanId",
        state = state,
        principal = Usdc.ofRaw(principal),
        accruedInterest = Usdc.ofRaw(accruedInterest),
        repaid = Usdc.ofRaw(repaid),
        // Only the rate is recorded on-chain per loan, not the tier.
        tier = Tier.GOLD,
        openedLabel = buildString {
            append(percent(rateBps))
            append(" APR · due ")
            append(deadlineAt.asDate())
        },
        deadlineLabel = deadlineAt.asDate(),
        remainingLabel = remainingLabel(state, deadlineAt, now),
        openTxHash = null,
        borrower = Address.parseOrNull(borrower),
        accrual = null,
    )
}

/** "5d left", "Closed", "3d overdue" — never negative days. */
private fun remainingLabel(state: LoanState, deadline: Instant, now: Instant): String {
    if (state == LoanState.REPAID || state == LoanState.LIQUIDATED) return "Closed"
    val days = (deadline - now).inWholeDays
    return when {
        days > 1 -> "${days}d left"
        days.toInt() == 1 -> "1d left"
        days.toInt() == 0 -> "due today"
        else -> "${abs(days)}d overdue"
    }
}

// ── Credit ────────────────────────────────────────────────────────────────────

fun CreditLineDto.toDomain(config: PoolConfigDto?, nextDeadline: Instant? = null) =
    credit.trace.domain.model.CreditLine(
        limit = Usdc.ofRaw(limit),
        used = Usdc.ofRaw(used),
        available = Usdc.ofRaw(available),
        interestRateBps = interestRateBps.toIntOrNull() ?: 0,
        tier = tier.toDomain(),
        frozen = frozen,
        limitIncreaseDays = config?.limitIncreaseDays ?: 0,
        nextDeadlineLabel = nextDeadline?.asDate() ?: "",
    )

fun RateLimitStatusDto.toDomain(now: Instant = Clock.System.now()) = RateLimit(
    used = Usdc.ofRaw(windowUsed),
    dailyLimit = Usdc.ofRaw(dailyLimit),
    resetsInLabel = durationLabel(Instant.fromEpochSeconds(windowResetsAt) - now),
)

// ── Pool and analytics ────────────────────────────────────────────────────────

fun ProtocolStatsDto.toDomain(
    config: PoolConfigDto?,
    distribution: List<ScoreBucketDto>,
    lastBlock: String?,
) = PoolStats(
    tvl = Usdc.ofRaw(tvl),
    borrowed = Usdc.ofRaw(totalBorrowVolume),
    available = Usdc.ofRaw(tvl) - Usdc.ofRaw(totalBorrowVolume),
    utilisationBps = utilisationBps,
    kinkBps = config?.kinkBps ?: 7_000,
    capBps = config?.capBps ?: 9_000,
    activeBorrowers = activeBorrowers,
    averageScore = averageScore,
    borrowersByTier = distribution.toTierCounts(),
    lastBlock = lastBlock,
)

/** Folds the API's 50-point score buckets into tier counts. */
fun List<ScoreBucketDto>.toTierCounts(): Map<Tier, Int> {
    val counts = groupBy { Tier.of(it.bucket) }.mapValues { (_, buckets) -> buckets.sumOf { it.count } }
    // Every tier present, so the dashboard still renders five rows when one is empty.
    return Tier.entries.associateWith { counts[it] ?: 0 }
}

fun BorrowEventDto.toActivity(now: Instant = Clock.System.now()) = ActivityItem(
    kind = when (state) {
        LoanStateDto.Repaid -> ActivityKind.REPAID
        LoanStateDto.WrittenOff, LoanStateDto.Defaulted -> ActivityKind.LIQUIDATED
        else -> ActivityKind.BORROWED
    },
    title = "${state.verb()} ${Usdc.ofRaw(amount).compactLabel()}",
    detail = Address.parseOrNull(borrower)?.short() ?: borrower,
    amountLabel = Usdc.ofRaw(amount).compactLabel(),
    agoLabel = agoLabel(now - Instant.fromEpochSeconds(timestamp)),
    tier = tier.toDomain(),
)

private fun LoanStateDto.verb(): String = when (this) {
    LoanStateDto.Repaid -> "Repaid"
    LoanStateDto.WrittenOff, LoanStateDto.Defaulted -> "Liquidated"
    else -> "Borrowed"
}

// ── Score ─────────────────────────────────────────────────────────────────────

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

fun ScoreHistoryItemDto.toScoreEvent(now: Instant = Clock.System.now()): ScoreEvent {
    val kind = source.toSignalKind()
    return ScoreEvent(
        title = source.humanise(),
        detail = listOfNotNull(
            blockNumber?.let { "block $it" },
            txHash?.take(10),
        ).joinToString(" · ").ifEmpty { source },
        points = score - previousScore,
        resultingScore = score,
        agoLabel = recordedAt.parseIso()?.let { agoLabel(now - it) } ?: recordedAt,
        kind = kind,
    )
}

/** No /signals endpoint exists, so the breakdown is the event log grouped by source.
 *  Magnitude is each group's share of the largest contribution. */
fun List<ScoreHistoryItemDto>.toSignals(): List<ScoreSignal> {
    val grouped = groupBy { it.source }
        .map { (source, items) ->
            source to items.sumOf { it.score - it.previousScore }
        }
        .filter { (_, points) -> points != 0 }
        .sortedByDescending { (_, points) -> abs(points) }

    val largest = grouped.maxOfOrNull { (_, points) -> abs(points) }?.toFloat() ?: 1f
    return grouped.map { (source, points) ->
        val count = this.count { it.source == source }
        ScoreSignal(
            label = source.humanise() + if (count > 1) " (×$count)" else "",
            detail = "$count signal${if (count == 1) "" else "s"}",
            points = points,
            magnitude = if (largest == 0f) 0f else abs(points) / largest,
            kind = source.toSignalKind(),
        )
    }
}

// Penalties first: LATE_REPAYMENT_PENALTY contains "repayment" and would otherwise read as one.
private fun String.toSignalKind(): SignalKind = when {
    contains("penalt", true) || contains("late", true) || contains("default", true) -> SignalKind.PENALTY
    contains("decay", true) || contains("inactiv", true) -> SignalKind.DECAY
    contains("repay", true) || contains("loan", true) -> SignalKind.REPAYMENT
    contains("attest", true) || contains("eas", true) -> SignalKind.ATTESTATION
    contains("dao", true) || contains("govern", true) || contains("vote", true) -> SignalKind.GOVERNANCE
    contains("hold", true) || contains("balance", true) -> SignalKind.HOLDINGS
    contains("stake", true) || contains("sbt", true) -> SignalKind.STAKE
    contains("age", true) -> SignalKind.WALLET_AGE
    else -> SignalKind.ATTESTATION
}

/** `SCORE_UPDATE_ON_TIME_REPAYMENT` → `On time repayment`. */
private fun String.humanise(): String =
    replace('_', ' ').replace('-', ' ').trim().lowercase()
        .replaceFirstChar { it.uppercase() }

// ── Liquidations ──────────────────────────────────────────────────────────────

fun LiquidationRecordDto.toDomain(now: Instant = Clock.System.now()) = Liquidation(
    loanId = if (loanId.startsWith("#")) loanId else "#$loanId",
    borrower = Address.parseOrNull(borrower) ?: Address.ZERO,
    recovered = Usdc.ofRaw(recoveredAmount),
    writtenOff = Usdc.ofRaw(writtenOffAmount),
    txHash = txHash.take(10),
    agoLabel = liquidatedAt.parseIso()?.let { agoLabel(now - it) } ?: liquidatedAt,
)

fun LiquidationStatsDto.toDomain() = LiquidationStats(
    total = totalLiquidations,
    recovered = Usdc.ofRaw(totalRecovered),
    writtenOff = Usdc.ofRaw(totalWrittenOff),
    last24h = last24hCount,
    // A protocol constant; the stats endpoint doesn't report it.
    recoverySplit = listOf(
        "Pool reimbursement" to 82,
        "Reserve top-up" to 12,
        "Keeper incentive" to 6,
    ),
)

// ── Dates and formatting ──────────────────────────────────────────────────────
// The domain models carry label strings rather than instants, so formatting has to happen here.

private val MONTHS = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

internal fun Instant.asDate(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    return "${MONTHS[local.month.ordinal]} ${local.day}, ${local.year}"
}

internal fun String.parseIso(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

internal fun agoLabel(elapsed: kotlin.time.Duration): String {
    val seconds = elapsed.inWholeSeconds
    return when {
        seconds < 45 -> "just now"
        seconds < 3_600 -> "${elapsed.inWholeMinutes}m ago"
        seconds < 86_400 -> "${elapsed.inWholeHours}h ago"
        else -> "${elapsed.inWholeDays}d ago"
    }
}

private fun durationLabel(remaining: kotlin.time.Duration): String {
    if (remaining.isNegative()) return "now"
    val hours = remaining.inWholeHours
    val minutes = remaining.inWholeMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun percent(bps: Int): String = "${bps / 100}.${(bps % 100) / 10}%"

/** "$12.42M", for activity titles. */
private fun Usdc.compactLabel(): String {
    val units = raw.doubleValue(false) / 1_000_000.0
    return when {
        units >= 1_000_000 -> "$" + ((units / 1_000_000 * 100).toLong() / 100.0) + "M"
        units >= 1_000 -> "$" + units.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
        else -> "$" + ((units * 100).toLong() / 100.0)
    }
}
