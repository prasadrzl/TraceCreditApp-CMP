package credit.trace.domain.model

import credit.trace.chain.Usdc
import kotlin.time.Instant

// The supply side: an LP position and the vault's terms.

data class LpPosition(
    val value: Usdc,
    val shares: String,
    val poolSharePercent: Double,
    val netApyBps: Int,
    val dailyYield: Usdc,
    val annualYield: Usdc,
    val pendingYield: Usdc,
    val deposited: Usdc,
)

data class NetPosition(val net: Usdc, val lpValue: Usdc, val debt: Usdc, val yieldEarned: Usdc)

// ── Lending detail ────────────────────────────────────────────────────────────

data class LpTransaction(val txHash: String?, val amount: Usdc, val occurredAt: Instant, val inbound: Boolean)

data class VaultTerms(
    /** USDC per share. */
    val sharePrice: Double,
    val grossApyBps: Int,
    val reserveFactorBps: Int,
    val netApyBps: Int,
    val reserveFund: Usdc,
)
