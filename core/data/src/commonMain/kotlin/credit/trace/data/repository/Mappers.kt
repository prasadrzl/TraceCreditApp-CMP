@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant
import com.ionspin.kotlin.bignum.integer.BigInteger
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** DTO to domain. Raw 6-decimal strings become [Usdc] here and nowhere else. */

fun TierDto.toDomain(): Tier = when (this) {
    TierDto.None, TierDto.Bronze -> Tier.BRONZE
    TierDto.Silver -> Tier.SILVER
    TierDto.Gold -> Tier.GOLD
    TierDto.Platinum -> Tier.PLATINUM
    TierDto.Diamond -> Tier.DIAMOND
}

/** written_off maps to LIQUIDATED: one outcome to a borrower, and the UI treats them alike. */
fun String.toLoanState(): LoanState = when (lowercase().replace('-', '_')) {
    "active" -> LoanState.ACTIVE
    "grace_period", "grace" -> LoanState.GRACE
    "repaid" -> LoanState.REPAID
    "defaulted" -> LoanState.DEFAULTED
    "written_off", "liquidated" -> LoanState.LIQUIDATED
    else -> LoanState.ACTIVE
}

// ── Loans ─────────────────────────────────────────────────────────────────────

fun LoanDto.toDomain(now: Instant = Clock.System.now()): Loan {
    val state = status.toLoanState()
    val due = Instant.fromEpochSeconds(dueTime)
    return Loan(
        id = loanId.withHash(),
        state = state,
        principal = Usdc.ofRaw(principal),
        accruedInterest = Usdc.ofRaw(accruedInterest),
        repaid = if (state == LoanState.REPAID) Usdc.ofRaw(principal) else Usdc.ZERO,
        tier = Tier.GOLD,
        openedLabel = "${percent(rateBps)} APR · due ${due.asDate()}",
        deadlineLabel = due.asDate(),
        remainingLabel = remainingLabel(state, due, now),
        borrower = Address.parseOrNull(borrower),
        accrual = LoanAccrual(
            dailyRate = Usdc.ZERO,
            projectedTotal = Usdc.ofRaw(totalOwed),
            blocksElapsed = "—",
            elapsedLabel = if (isOverdue) "past deadline" else "within term",
            openedAtLabel = if (startTime > 0) Instant.fromEpochSeconds(startTime).asDate() else "—",
            aprBps = rateBps,
        ),
    )
}

fun PortfolioLoanDto.toDomain(now: Instant = Clock.System.now()): Loan {
    val state = status.toLoanState()
    val due = Instant.fromEpochSeconds(dueAt.toLongOrNull() ?: 0)
    return Loan(
        id = loanId.withHash(),
        state = state,
        principal = Usdc.ofRaw(principal),
        accruedInterest = Usdc.ofRaw(accruedInterest),
        repaid = if (state == LoanState.REPAID) Usdc.ofRaw(principal) else Usdc.ZERO,
        tier = Tier.GOLD,
        openedLabel = "${percent(rateBps)} APR · due ${due.asDate()}",
        deadlineLabel = due.asDate(),
        remainingLabel = remainingLabel(state, due, now),
        accrual = LoanAccrual(
            dailyRate = Usdc.ZERO,
            projectedTotal = Usdc.ofRaw(principal) + Usdc.ofRaw(accruedInterest),
            blocksElapsed = "—",
            elapsedLabel = "—",
            openedAtLabel = createdAt.parseIso()?.asDate() ?: "—",
            aprBps = rateBps,
        ),
    )
}

private fun String.withHash() = if (startsWith("#")) this else "#$this"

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

/** From the DB profile: decimal units, and it carries the tier and rate the chain endpoint lacks. */
fun PortfolioDto.toCreditLine(config: PoolConfigDto?) = CreditLine(
    limit = Usdc.ofUnits(creditLimit),
    used = Usdc.ofUnits(creditUsed),
    available = Usdc.ofUnits(creditAvailable),
    interestRateBps = interestRateBps,
    tier = tier.toDomain(),
    limitIncreaseDays = config?.limitIncreaseDays ?: 0,
)

fun BorrowerProfileDto.toRateLimit() = RateLimit(
    used = Usdc.ofUnits(rateLimitUsed),
    dailyLimit = Usdc.ofUnits(rateLimit24h),
    resetsInLabel = "24h window",
)

// ── Pool and analytics ────────────────────────────────────────────────────────

fun ProtocolStatsDto.toDomain(
    config: PoolConfigDto?,
    distribution: ScoreDistributionDto?,
    lastBlock: String?,
) = PoolStats(
    tvl = Usdc.ofRaw(tvl),
    borrowed = Usdc.ofRaw(totalBorrowVolume),
    available = Usdc.ofRaw(tvl) - Usdc.ofRaw(totalBorrowVolume),
    utilisationBps = utilisationBps,
    kinkBps = config?.kinkBps ?: 7_000,
    capBps = config?.capBps ?: 9_000,
    activeBorrowers = activeBorrowers,
    totalBorrowers = totalBorrowers,
    averageScore = averageScore,
    borrowersByTier = distribution.toTierCounts(),
    lastBlock = lastBlock,
)

/** /analytics/score-distribution already groups by tier name. */
fun ScoreDistributionDto?.toTierCounts(): Map<Tier, Int> {
    val byName = this?.tiers.orEmpty()
    return Tier.entries.associateWith { byName[it.label] ?: byName[it.name] ?: 0 }
}

fun AtRiskDto.toDomain() = AtRiskPosition(
    address = Address.parseOrNull(borrower) ?: Address.ZERO,
    tier = tier.toDomain(),
    debt = Usdc.ofRaw(debt),
    ltvLabel = "$ltv% / $threshold%",
    // The API sends health as a percent; the UI works in health factors.
    healthFactor = health / 100.0,
)

fun BorrowEventDto.toActivity(now: Instant = Clock.System.now()) = ActivityItem(
    kind = ActivityKind.BORROWED,
    title = "Borrowed ${Usdc.ofRaw(amount).compactLabel()}",
    detail = Address.parseOrNull(borrower)?.short() ?: borrower,
    amountLabel = Usdc.ofRaw(amount).compactLabel(),
    agoLabel = agoLabel(now - Instant.fromEpochSeconds(timestamp)),
    tier = tier.toDomain(),
)

fun List<DailyVolumeDto>.toBars(): List<VolumeBar> {
    val peak = flatMap { listOf(it.borrowVolume, it.repayVolume) }
        .mapNotNull { it.toDoubleOrNull() }
        .maxOrNull()?.takeIf { it > 0.0 }
    return map {
        VolumeBar(
            dateLabel = it.date.asShortDate(),
            borrow = if (peak == null) 0f else ((it.borrowVolume.toDoubleOrNull() ?: 0.0) / peak).toFloat(),
            repay = if (peak == null) 0f else ((it.repayVolume.toDoubleOrNull() ?: 0.0) / peak).toFloat(),
        )
    }
}

/** "2026-09-09" to "Sep 9". */
private fun String.asShortDate(): String {
    val parts = split("-")
    if (parts.size != 3) return this
    val month = parts[1].toIntOrNull()?.minus(1)?.takeIf { it in MONTHS.indices } ?: return this
    return "${MONTHS[month]} ${parts[2].trimStart('0')}"
}

fun PoolConfigDto.toTierTerms(): List<TierTerms> = Tier.entries.mapNotNull { tier ->
    tiers[tier.label]?.let {
        TierTerms(tier, Usdc.ofUnits(it.creditLimitUsdc.toString()), it.interestRateBps)
    }
}

// ── Score ─────────────────────────────────────────────────────────────────────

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
    kind = signalType.toSignalKind(sourceType),
)

/**
 * No /signals endpoint exists, so the breakdown is the event log grouped by signal type.
 * Magnitude is each group's share of the largest contribution.
 */
fun List<ScoreEventDto>.toSignals(): List<ScoreSignal> {
    val grouped = groupBy { it.signalType }
        .map { (type, events) -> Triple(type, events.sumOf { it.delta }, events) }
        .filter { (_, points, _) -> points != 0 }
        .sortedByDescending { (_, points, _) -> abs(points) }

    val largest = grouped.maxOfOrNull { (_, points, _) -> abs(points) }?.toFloat() ?: 1f
    return grouped.map { (type, points, events) ->
        val count = events.size
        ScoreSignal(
            label = events.first().signalSub.ifBlank { type.humanise() } +
                if (count > 1) " (×$count)" else "",
            detail = "$count signal${if (count == 1) "" else "s"}",
            points = points,
            magnitude = if (largest == 0f) 0f else abs(points) / largest,
            kind = type.toSignalKind(events.first().sourceType),
        )
    }
}

// Penalties first: LATE_REPAYMENT contains "repayment" and would otherwise read as one.
private fun String.toSignalKind(sourceType: String = ""): SignalKind {
    val s = "$this $sourceType"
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

/** `LATE_REPAYMENT` → `Late repayment`. */
private fun String.humanise(): String =
    replace('_', ' ').replace('-', ' ').trim().lowercase()
        .replaceFirstChar { it.uppercase() }

fun PortfolioEventDto.toActivity(now: Instant = Clock.System.now()) = ActivityItem(
    kind = signalType.toSignalKind(sourceType).toActivityKind(),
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

// ── Attestations ──────────────────────────────────────────────────────────────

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

// ── Liquidations ──────────────────────────────────────────────────────────────

fun LiquidationRecordDto.toDomain(now: Instant = Clock.System.now()) = Liquidation(
    loanId = loanId.withHash(),
    borrower = Address.parseOrNull(borrower) ?: Address.ZERO,
    recovered = Usdc.ofRaw(recoveredAmount),
    writtenOff = Usdc.ofRaw(writtenOffAmount),
    txHash = txHash.take(10),
    agoLabel = liquidatedAt.parseIso()?.let { agoLabel(now - it) } ?: liquidatedAt,
)

fun LiquidationStatsDto.toDomain() = LiquidationStats(
    total = total,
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

// ── Vault ─────────────────────────────────────────────────────────────────────

fun PortfolioDto.toLpPosition() = LpPosition(
    value = Usdc.ofUnits(lpCurrentValue),
    shares = lpShares.substringBefore('.'),
    poolSharePercent = lpPoolShareBps / 100.0,
    netApyBps = lpApyBps,
    dailyYield = Usdc(Usdc.ofUnits(lpInterestEarned).raw / BigInteger.fromInt(365)),
    annualYield = Usdc.ofUnits(lpInterestEarned),
    pendingYield = Usdc.ofUnits(lpInterestEarned),
    deposited = Usdc.ofUnits(lpDeposited),
)

fun VaultStatsDto.toVaultTerms(apy: ApyStatsDto) = VaultTerms(
    // sharePrice is raw 6-decimal: "1000000" is $1.00.
    sharePrice = "$" + (Usdc.ofRaw(sharePrice).raw.doubleValue(false) / 1_000_000.0),
    grossApyBps = apy.grossApyBps.toIntOrNull() ?: 0,
    reserveFactorBps = apy.reserveShareBps,
    netApyBps = ((apy.netLpApyPercent.toDoubleOrNull() ?: 0.0) * 100).toInt(),
    reserveFund = Usdc.ofRaw(reserveBalance),
)

// ── Dates and formatting ──────────────────────────────────────────────────────
// The domain models carry label strings rather than instants, so formatting happens here.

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

private fun percent(bps: Int): String = "${bps / 100}.${(bps % 100) / 10}%"

/** "$12.42M", for activity titles. */
internal fun Usdc.compactLabel(): String {
    val units = raw.doubleValue(false) / 1_000_000.0
    return when {
        units >= 1_000_000 -> "$" + ((units / 1_000_000 * 100).toLong() / 100.0) + "M"
        units >= 1_000 -> "$" + units.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
        else -> "$" + ((units * 100).toLong() / 100.0)
    }
}
