package credit.trace.data

import kotlinx.serialization.builtins.ListSerializer

/**
 * One service per Nest controller, mirroring the `web/lib/api` modules.
 *
 * Paths match the Nest controllers exactly; the `/api/v1` prefix lives in [ApiConfig.baseUrl].
 */

class ScoreService(private val api: ApiClient) {
    suspend fun score(wallet: String) =
        api.get("/score/$wallet", WalletScoreDto.serializer())

    suspend fun history(wallet: String, limit: Int = 30) =
        api.get("/score/$wallet/history", ListSerializer(ScoreHistoryItemDto.serializer()), mapOf("limit" to limit))

    suspend fun events(wallet: String, limit: Int = 50) =
        api.get("/score/$wallet/events", ListSerializer(ScoreHistoryItemDto.serializer()), mapOf("limit" to limit))
}

class CreditService(private val api: ApiClient) {
    suspend fun line(wallet: String) =
        api.get("/credit/$wallet/line", CreditLineDto.serializer())

    suspend fun rateLimit(wallet: String) =
        api.get("/credit/$wallet/rate-limit", RateLimitStatusDto.serializer())
}

class PositionsService(private val api: ApiClient) {
    suspend fun forWallet(wallet: String) =
        api.get("/positions/$wallet", BorrowerPositionsDto.serializer())

    suspend fun loan(loanId: String) =
        api.get("/positions/loan/$loanId", LoanDto.serializer())
}

class VaultService(private val api: ApiClient) {
    suspend fun stats() = api.get("/vault/stats", VaultStatsDto.serializer())
    suspend fun shares(wallet: String) = api.get("/vault/shares/$wallet", SharesValueDto.serializer())
}

class YieldService(private val api: ApiClient) {
    suspend fun apy() = api.get("/yield/apy", ApyStatsDto.serializer())
    suspend fun pending(wallet: String) = api.get("/yield/pending/$wallet", PendingYieldDto.serializer())
}

class PoolService(private val api: ApiClient) {
    suspend fun config() = api.get("/pool/config", PoolConfigDto.serializer())
    suspend fun overview() = api.get("/pool/overview", PoolOverviewDto.serializer())
    suspend fun borrows(limit: Int = 20) =
        api.get("/pool/borrows", ListSerializer(BorrowEventDto.serializer()), mapOf("limit" to limit))
    suspend fun liquidations(limit: Int = 20) =
        api.get("/pool/liquidations", ListSerializer(LiquidationRecordDto.serializer()), mapOf("limit" to limit))
}

class AnalyticsService(private val api: ApiClient) {
    suspend fun protocol() = api.get("/analytics/protocol", ProtocolStatsDto.serializer())
    suspend fun volume(days: Int = 30) =
        api.get("/analytics/volume", ListSerializer(DailyVolumeDto.serializer()), mapOf("days" to days))
    suspend fun scoreDistribution() =
        api.get("/analytics/score-distribution", ListSerializer(ScoreBucketDto.serializer()))
}

class LiquidationService(private val api: ApiClient) {
    suspend fun recent(limit: Int = 20) =
        api.get("/liquidation", ListSerializer(LiquidationRecordDto.serializer()), mapOf("limit" to limit))
    suspend fun stats() = api.get("/liquidation/stats", LiquidationStatsDto.serializer())
}

class PriceService(private val api: ApiClient) {
    suspend fun usdc() = api.get("/price/usdc", PriceDataDto.serializer())
}

@kotlinx.serialization.Serializable
data class ScoreBucketDto(val bucket: Int, val count: Int)
