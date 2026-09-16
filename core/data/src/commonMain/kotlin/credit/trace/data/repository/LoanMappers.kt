package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Clock
import kotlin.time.Instant

// Loans and the debt series. Raw 6-decimal strings become [Usdc] here.

fun LoanDto.toDomain(): Loan {
    val state = status.toLoanState()
    return Loan(
        id = loanId.withHash(),
        state = state,
        principal = Usdc.ofRaw(principal),
        accruedInterest = Usdc.ofRaw(accruedInterest),
        repaid = if (state == LoanState.REPAID) Usdc.ofRaw(principal) else Usdc.ZERO,
        tier = Tier.GOLD,
        interestRateBps = rateBps,
        deadline = Instant.fromEpochSeconds(dueTime),
        openedAt = startTime.epochSecondsOrNull(),
        borrower = Address.parseOrNull(borrower),
        accrual = LoanAccrual(
            dailyRate = Usdc.ZERO,
            projectedTotal = Usdc.ofRaw(totalOwed),
            blocksElapsed = null,
            aprBps = rateBps,
        ),
    )
}

fun PortfolioLoanDto.toDomain(): Loan {
    val state = status.toLoanState()
    return Loan(
        id = loanId.withHash(),
        state = state,
        principal = Usdc.ofRaw(principal),
        accruedInterest = Usdc.ofRaw(accruedInterest),
        repaid = if (state == LoanState.REPAID) Usdc.ofRaw(principal) else Usdc.ZERO,
        tier = Tier.GOLD,
        interestRateBps = rateBps,
        deadline = Instant.fromEpochSeconds(dueAt.toLongOrNull() ?: 0),
        openedAt = createdAt.parseIso(),
        accrual = LoanAccrual(
            dailyRate = Usdc.ZERO,
            projectedTotal = Usdc.ofRaw(principal) + Usdc.ofRaw(accruedInterest),
            blocksElapsed = null,
            aprBps = rateBps,
        ),
    )
}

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
