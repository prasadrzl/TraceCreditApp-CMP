package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Credit line and rate limit, from the DB-backed profile.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `CreditDto.kt` to `CreditMappers.kt`.
 */
// ── /credit ───────────────────────────────────────────────────────────────────

/** Chain-backed: no tier or rate, unlike the DB profile. */
@Serializable
data class CreditLineDto(
    val wallet: String = "",
    val limit: String = "0",
    val used: String = "0",
    val available: String = "0",
    val frozen: Boolean = false,
    val lastIncreaseAt: Long = 0,
)

@Serializable
data class RateLimitStatusDto(
    val wallet: String = "",
    val tier: Int = 0,
    val dailyLimit: String = "0",
    val remaining: String = "0",
    val windowUsed: String = "0",
    val windowResetsAt: Long = 0,
)
