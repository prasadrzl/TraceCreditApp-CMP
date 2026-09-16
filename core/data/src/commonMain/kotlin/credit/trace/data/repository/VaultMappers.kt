@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import com.ionspin.kotlin.bignum.integer.BigInteger
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Clock
import kotlin.time.Instant

// LP position, vault terms, yield history and vault transactions.

/** Daily LP APY vs borrow volume, each normalised against its own peak, dated. */
fun List<YieldPointDto>.toYieldSeries(): List<YieldBar> {
    val apyPeak = maxOfOrNull { it.lpApyBps }?.toFloat()?.takeIf { it > 0f } ?: 1f
    val borrowPeak = mapNotNull { it.borrowed.toDoubleOrNull() }.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    return map {
        YieldBar(
            dateLabel = it.date.asShortDate(),
            yieldShare = it.lpApyBps / apyPeak,
            borrowShare = ((it.borrowed.toDoubleOrNull() ?: 0.0) / borrowPeak).toFloat(),
            apyBps = it.lpApyBps,
        )
    }
}

fun VaultTransactionDto.toDomain(now: Instant = Clock.System.now()): LpTransaction = LpTransaction(
    kind = if (kind == "withdraw") "Withdrawal" else "Deposit",
    txHash = txHash?.take(10) ?: "\u2014",
    amount = Usdc.ofUnits(amount),
    dateLabel = occurredAt.parseIso()?.asDate() ?: occurredAt.take(10),
    inbound = kind != "withdraw",
)

/**
 * Outstanding debt per day, oldest first.
 *
 * A loan counts from the day it opened; an open one counts to today, a settled one to its due
 * date since the API does not record when it was repaid.
 */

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
