package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Score, its events, its decay, and the attestations behind it.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `ScoreDto.kt` to `ScoreMappers.kt`.
 */
// ── /score ────────────────────────────────────────────────────────────────────

@Serializable
data class WalletScoreDto(
    val wallet: String = "",
    val score: Int = 0,
    val tier: TierDto = TierDto.None,
    val hasSbt: Boolean = false,
    val isFrozen: Boolean = false,
    val isBlacklisted: Boolean = false,
    val creditLimit: String = "0",
    val interestRateBps: String = "0",
    val lockupEnds: Long = 0,
    val lastActivity: Long = 0,
)

/** Decimal units for credit, unlike the chain-backed /credit endpoint. */
@Serializable
data class BorrowerProfileDto(
    val wallet: String = "",
    val score: Int = 0,
    val tier: TierDto = TierDto.None,
    val creditLimit: String = "0",
    val creditUsed: String = "0",
    val interestRateBps: Int = 0,
    val rateLimit24h: String = "0",
    val rateLimitUsed: String = "0",
    val sbtMinted: Boolean = false,
    val sbtTokenId: String? = null,
    val nextTier: String = "",
    val nextTierScore: Int = 0,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class ScoreHistoryItemDto(
    val wallet: String = "",
    val score: Int = 0,
    val previousScore: Int = 0,
    val tier: TierDto = TierDto.None,
    val source: String = "",
    val txHash: String? = null,
    val blockNumber: String? = null,
    val recordedAt: String = "",
)

@Serializable
data class ScoreEventDto(
    val id: String = "",
    val wallet: String = "",
    val signalType: String = "",
    val signalSub: String = "",
    val source: String = "",
    val sourceType: String = "",
    val delta: Int = 0,
    val scoreAfter: Int = 0,
    val txHash: String? = null,
    val blockNumber: String? = null,
    val occurredAt: String = "",
)

@Serializable
data class DecayEntryDto(
    val id: String = "",
    val signalType: String = "",
    val signalSub: String = "",
    val source: String = "",
    val delta: Int = 0,
    val startsAt: String = "",
    val endsAt: String = "",
    val decayDays: Int = 0,
    val elapsed: Double = 0.0,
    val daysLeft: Int = 0,
    val expiringSoon: Boolean = false,
)

// ── /attestation ──────────────────────────────────────────────────────────────

@Serializable
data class AttestationConfigDto(val requiredQuorum: Int = 3, val quorumWindow: String = "0")

@Serializable
data class AttestationUpdateDto(
    val newScore: String = "0",
    val previousScore: String = "0",
    val txHash: String = "",
    val blockNumber: String = "",
    val timestamp: String = "0",
)

@Serializable
data class AttestationHistoryDto(val wallet: String = "", val scoreUpdates: List<AttestationUpdateDto> = emptyList())
