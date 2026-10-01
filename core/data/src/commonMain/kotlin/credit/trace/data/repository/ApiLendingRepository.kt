package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.LendingRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class ApiLendingRepository(
    private val vault: VaultService,
    private val yields: YieldService,
    private val portfolio: PortfolioCache,
    private val connection: ConnectionMonitor,
) : LendingRepository {

    /** From /portfolio: /vault/shares reads the chain and 404s while the contracts are empty. */
    override fun position(wallet: Address): Flow<LpPosition> =
        poll(connection, "lending.position", RefetchIntervals.FAST) {
            portfolio.get(wallet).toLpPosition()
        }

    override fun yieldSeries(days: Int): Flow<List<YieldBar>> =
        poll(connection, "lending.yieldSeries", RefetchIntervals.SLOW) {
            yields.history(days).toYieldSeries()
        }

    override fun transactions(wallet: Address): Flow<List<LpTransaction>> =
        poll(connection, "lending.transactions", RefetchIntervals.SLOW) {
            vault.transactions(wallet.value).map { it.toDomain() }
        }

    override fun vaultTerms(): Flow<VaultTerms> = poll(connection, "lending.vaultTerms", RefetchIntervals.SLOW) {
        coroutineScope {
            val stats = async { vault.stats() }
            val apy = async { yields.apy() }
            stats.await().toVaultTerms(apy.await())
        }
    }
}
