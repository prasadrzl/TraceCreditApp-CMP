package credit.trace.data

import kotlinx.serialization.builtins.ListSerializer

/** One service per Nest controller. The `/api/v1` prefix lives in [ApiConfig.baseUrl]. */

class ScoreService(private val api: ApiClient) {
    suspend fun score(wallet: String) =
        api.get("/score/$wallet", WalletScoreDto.serializer())

    /** DB-backed, and the only source of the rate limit and SBT token id that has real data. */
    suspend fun profile(wallet: String) =
        api.get("/score/$wallet/profile", BorrowerProfileDto.serializer())

    suspend fun history(wallet: String, limit: Int = 30) =
        api.get("/score/$wallet/history", ListSerializer(ScoreHistoryItemDto.serializer()), mapOf("limit" to limit))

    suspend fun events(wallet: String, limit: Int = 50) =
        api.get("/score/$wallet/events", ListSerializer(ScoreEventDto.serializer()), mapOf("limit" to limit))

    suspend fun decay(wallet: String) =
        api.get("/score/$wallet/decay", ListSerializer(DecayEntryDto.serializer()))
}

class CreditService(private val api: ApiClient) {
    suspend fun line(wallet: String) =
        api.get("/credit/$wallet/line", CreditLineDto.serializer())

    suspend fun rateLimit(wallet: String) =
        api.get("/credit/$wallet/rate-limit", RateLimitStatusDto.serializer())
}

class PositionsService(private val api: ApiClient) {
    /** Returns a bare array, not an object. */
    suspend fun forWallet(wallet: String) =
        api.get("/positions/$wallet", ListSerializer(LoanDto.serializer()))

    suspend fun loan(loanId: String) =
        api.get("/positions/loan/$loanId", LoanDto.serializer())

    suspend fun snapshots(wallet: String) =
        api.get("/positions/snapshots/$wallet", ListSerializer(LoanSnapshotDto.serializer()))
}

class PortfolioService(private val api: ApiClient) {
    suspend fun forWallet(wallet: String) =
        api.get("/portfolio/$wallet", PortfolioDto.serializer())
}

class VaultService(private val api: ApiClient) {
    suspend fun stats() = api.get("/vault/stats", VaultStatsDto.serializer())
    suspend fun shares(wallet: String) = api.get("/vault/shares/$wallet", SharesValueDto.serializer())
    suspend fun transactions(wallet: String) =
        api.get("/vault/transactions/$wallet", ListSerializer(VaultTransactionDto.serializer()))
}

class YieldService(private val api: ApiClient) {
    suspend fun apy() = api.get("/yield/apy", ApyStatsDto.serializer())
    suspend fun history(days: Int = 7) =
        api.get("/yield/history", ListSerializer(YieldPointDto.serializer()), mapOf("days" to days))
}

class PoolService(private val api: ApiClient) {
    suspend fun config() = api.get("/pool/config", PoolConfigDto.serializer())
    suspend fun overview() = api.get("/pool/overview", PoolOverviewDto.serializer())
    suspend fun atRisk() = api.get("/pool/at-risk", ListSerializer(AtRiskDto.serializer()))
    suspend fun health() = api.get("/pool/health", ListSerializer(ComponentHealthDto.serializer()))
    suspend fun borrows(limit: Int = 20) =
        api.get("/pool/borrows", ListSerializer(BorrowEventDto.serializer()), mapOf("first" to limit))
}

class AnalyticsService(private val api: ApiClient) {
    suspend fun protocol() = api.get("/analytics/protocol", ProtocolStatsDto.serializer())
    suspend fun volume(days: Int = 30) =
        api.get("/analytics/volume", ListSerializer(DailyVolumeDto.serializer()), mapOf("days" to days))
    suspend fun scoreDistribution() =
        api.get("/analytics/score-distribution", ScoreDistributionDto.serializer())
    suspend fun depth(days: Int = 30) =
        api.get("/analytics/depth", ListSerializer(DepthPointDto.serializer()), mapOf("days" to days))
}

class LiquidationService(private val api: ApiClient) {
    suspend fun recent(limit: Int = 20) =
        api.get("/liquidation", ListSerializer(LiquidationRecordDto.serializer()), mapOf("limit" to limit))
    suspend fun stats() = api.get("/liquidation/stats", LiquidationStatsDto.serializer())
}

class AttestationService(private val api: ApiClient) {
    suspend fun config() = api.get("/attestation/config", AttestationConfigDto.serializer())
    suspend fun history(wallet: String) =
        api.get("/attestation/$wallet/history", AttestationHistoryDto.serializer())
}

class PriceService(private val api: ApiClient) {
    suspend fun usdc() = api.get("/price/usdc", PriceDataDto.serializer())
}
