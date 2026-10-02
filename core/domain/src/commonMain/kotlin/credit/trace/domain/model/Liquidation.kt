package credit.trace.domain.model

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import kotlin.time.Instant

/**
 * Default recovery and where the value goes.
 */
// ── Liquidations ──────────────────────────────────────────────────────────────

data class Liquidation(
    val loanId: String,
    val borrower: Address,
    val recovered: Usdc,
    val writtenOff: Usdc,
    val txHash: String,
    val occurredAt: Instant,
)

data class LiquidationStats(
    val total: Int,
    val recovered: Usdc,
    val writtenOff: Usdc,
    val last24h: Int,
    /** Where recovered value goes, in percent — pool, reserve, keeper. */
    val recoverySplit: List<RecoveryShare>,
)

/** Where recovered value goes. The destinations are a protocol rule; their wording is not. */
enum class RecoveryDestination { POOL, RESERVE, KEEPER }

data class RecoveryShare(val destination: RecoveryDestination, val percent: Int)
