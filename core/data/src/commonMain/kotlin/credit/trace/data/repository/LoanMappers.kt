@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

// Loans and the debt series. Raw 6-decimal strings become [Usdc] here.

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

/**
 * Outstanding debt per day, oldest first.
 *
 * A loan counts from the day it opened; an open one counts to today, a settled one to its due
 * date since the API does not record when it was repaid.
 */
fun List<LoanSnapshotDto>.toDebtSeries(days: Int, now: Instant = Clock.System.now()): List<Float> {
    val dayMs = 86_400_000L
    val end = now.toEpochMilliseconds()
    val start = end - (days - 1) * dayMs

    val spans = mapNotNull { l ->
        val from = l.createdAt.parseIso()?.toEpochMilliseconds() ?: return@mapNotNull null
        val settled = l.status.toLoanState().let { it == LoanState.REPAID || it == LoanState.LIQUIDATED }
        val to = if (settled) (l.dueAt.toLongOrNull() ?: 0L) * 1000 else Long.MAX_VALUE
        val owed = Usdc.ofRaw(l.principal).toUnitsFloat() + Usdc.ofRaw(l.accruedInterest).toUnitsFloat()
        Triple(from, to, owed)
    }

    return List(days) { i ->
        val day = start + i * dayMs
        spans.filter { (from, to, _) -> day >= from && day <= to }.fold(0f) { acc, (_, _, owed) -> acc + owed }
    }
}
