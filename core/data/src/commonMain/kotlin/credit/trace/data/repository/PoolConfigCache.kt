package credit.trace.data.repository

import credit.trace.data.PoolConfigDto
import credit.trace.data.PoolService

class PoolConfigCache(private val pool: PoolService) {
    private var cached: PoolConfigDto? = null

    suspend fun get(): PoolConfigDto? {
        cached?.let { return it }
        return runCatching { pool.config() }.getOrNull()?.also { cached = it }
    }
}
