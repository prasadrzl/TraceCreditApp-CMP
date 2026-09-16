package credit.trace.data.repository

import com.ionspin.kotlin.bignum.integer.BigInteger
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Instant

// LP position, vault terms, yield history and vault transactions.

/** Daily LP APY vs borrow volume, each normalised against its own peak, dated. */
fun List<YieldPointDto>.toYieldSeries(): List<YieldBar> {
    val apyPeak = maxOfOrNull { it.lpApyBps }?.toFloat()?.takeIf { it > 0f } ?: 1f
    val borrowPeak = mapNotNull { it.borrowed.toDoubleOrNull() }.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    return map {
        YieldBar(
            date = it.date.parseDay() ?: Instant.DISTANT_PAST,
            yieldShare = it.lpApyBps / apyPeak,
            borrowShare = ((it.borrowed.toDoubleOrNull() ?: 0.0) / borrowPeak).toFloat(),
            apyBps = it.lpApyBps,
        )
    }
}

fun VaultTransactionDto.toDomain(): LpTransaction = LpTransaction(
    txHash = txHash,
    amount = Usdc.ofUnits(amount),
    occurredAt = occurredAt.parseIso() ?: occurredAt.parseDay() ?: Instant.DISTANT_PAST,
    inbound = kind != "withdraw",
)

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
    sharePrice = Usdc.ofRaw(sharePrice).raw.doubleValue(false) / 1_000_000.0,
    grossApyBps = apy.grossApyBps.toIntOrNull() ?: 0,
    reserveFactorBps = apy.reserveShareBps,
    netApyBps = ((apy.netLpApyPercent.toDoubleOrNull() ?: 0.0) * 100).toInt(),
    reserveFund = Usdc.ofRaw(reserveBalance),
)
