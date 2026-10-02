package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * The ERC-4626 vault and its yield history.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `VaultDto.kt` to `VaultMappers.kt`.
 */
// ── /vault and /yield ─────────────────────────────────────────────────────────

@Serializable
data class VaultStatsDto(
    val totalAssets: String = "0",
    val totalShares: String = "0",
    val outstandingLoans: String = "0",
    val utilisationBps: Int = 0,
    /** Raw 6-decimal: "1000000" is 1.00. */
    val sharePrice: String = "0",
    val reserveBalance: String = "0",
    val maxUtilisationBps: Int = 0,
)

@Serializable
data class YieldPointDto(
    val date: String = "",
    val lpApyBps: Int = 0,
    val borrowed: String = "0",
    val utilisationBps: Int = 0,
)

/** Decimal units, from lp_positions. */
@Serializable
data class VaultTransactionDto(
    val kind: String = "deposit",
    val amount: String = "0",
    val shares: String = "0",
    val sharePrice: String = "0",
    val txHash: String? = null,
    val occurredAt: String = "",
)

@Serializable
data class SharesValueDto(val wallet: String = "", val shares: String = "0", val usdcValue: String = "0")

@Serializable
data class ApyStatsDto(
    val grossApyBps: String = "0",
    val grossApyPercent: String = "0",
    val netLpApyPercent: String = "0",
    val utilisationBps: String = "0",
    val lpShareBps: Int = 0,
    val reserveShareBps: Int = 0,
    val daoShareBps: Int = 0,
)
