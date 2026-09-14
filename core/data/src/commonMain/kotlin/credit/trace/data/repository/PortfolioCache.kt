@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.data.PortfolioDto
import credit.trace.data.PortfolioService

class PortfolioCache(private val portfolio: PortfolioService) {
    private var wallet: String? = null
    private var value: PortfolioDto? = null
    private var fetchedAtMs: Long = 0

    /** The most recently fetched summary, if any. */
    fun current(): PortfolioDto? = value

    suspend fun get(address: Address): PortfolioDto {
        val key = address.value.lowercase()
        val nowMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val cached = value
        if (cached != null && wallet == key && nowMs - fetchedAtMs < 5_000) return cached

        return portfolio.forWallet(key).also {
            wallet = key
            value = it
            fetchedAtMs = nowMs
        }
    }
}
