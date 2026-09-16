package credit.trace.data.repository

import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

// Credit line and rate limit, from the DB-backed profile.

/** From the DB profile: decimal units, and it carries the tier and rate the chain endpoint lacks. */
fun PortfolioDto.toCreditLine(config: PoolConfigDto?, now: Instant = Clock.System.now()) = CreditLine(
    limit = Usdc.ofUnits(creditLimit),
    used = Usdc.ofUnits(creditUsed),
    available = Usdc.ofUnits(creditAvailable),
    interestRateBps = interestRateBps,
    tier = tier.toDomain(),
    limitIncreaseDays = config?.limitIncreaseDays ?: 0,
    nextDeadline = now + 30.days,
)

fun BorrowerProfileDto.toRateLimit() = RateLimit(
    used = Usdc.ofUnits(rateLimitUsed),
    dailyLimit = Usdc.ofUnits(rateLimit24h),
    // The API reports a rolling 24h window without saying when it started.
    resetsAt = null,
)
