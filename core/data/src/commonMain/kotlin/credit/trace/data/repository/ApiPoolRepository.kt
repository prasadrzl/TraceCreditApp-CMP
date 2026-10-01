package credit.trace.data.repository

import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.PoolRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class ApiPoolRepository(
    private val analytics: AnalyticsService,
    private val pool: PoolService,
    private val config: PoolConfigCache,
    private val socket: ProtocolSocket,
    private val connection: ConnectionMonitor,
) : PoolRepository {

    override fun stats(): Flow<PoolStats> =
        pollOn(socket.poolChanged, connection, "pool.stats", RefetchIntervals.FAST) {
            coroutineScope {
                val protocol = async { analytics.protocol() }
                val distribution = async { runCatching { analytics.scoreDistribution() }.getOrNull() }
                protocol.await().toDomain(config.get(), distribution.await(), lastBlock = null)
            }
        }

    override fun atRisk(): Flow<List<AtRiskPosition>> =
        pollOn(socket.poolChanged, connection, "pool.atRisk", RefetchIntervals.FAST) {
            pool.atRisk().map { it.toDomain() }
        }

    override fun liveActivity(): Flow<List<ActivityItem>> =
        pollOn(socket.poolChanged, connection, "pool.liveActivity", RefetchIntervals.FAST) {
            pool.borrows(limit = 20).map { it.toActivity() }
        }

    override fun volume(days: Int): Flow<List<VolumeBar>> = poll(connection, "pool.volume", RefetchIntervals.SLOW) {
        analytics.volume(days).toBars()
    }

    override fun tierTerms(): Flow<List<TierTerms>> = poll(connection, "pool.tierTerms", RefetchIntervals.STATIC) {
        config.get()?.toTierTerms().orEmpty()
    }

    override fun depth(): Flow<MarketDepth> = poll(connection, "pool.depth", RefetchIntervals.SLOW) {
        coroutineScope {
            val buckets = async { runCatching { analytics.scoreDistribution().buckets }.getOrDefault(emptyList()) }
            val series = async { analytics.depth(days = 30) }
            val peak = buckets.await().maxOfOrNull { it.count }?.toFloat()?.takeIf { it > 0f } ?: 1f
            series.await().toDepth(buckets.await().map { it.count / peak })
        }
    }
}
