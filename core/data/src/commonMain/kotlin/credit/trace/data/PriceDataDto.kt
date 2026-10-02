package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Oracle prices.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `PriceDto.kt` to `PriceMappers.kt`.
 */
// ── /price ────────────────────────────────────────────────────────────────────

@Serializable
data class PriceDataDto(
    val asset: String = "",
    val priceUsd: String = "0",
    val rawAnswer: String = "0",
    val roundId: String = "",
    val updatedAt: Long = 0,
    val decimals: Int = 6,
)
