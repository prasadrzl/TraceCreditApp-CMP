package credit.trace.data.repository

import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*

// Credit line and rate limit, from the DB-backed profile.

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
