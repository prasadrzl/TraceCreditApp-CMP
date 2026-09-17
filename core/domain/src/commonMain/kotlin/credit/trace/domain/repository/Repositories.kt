package credit.trace.domain.repository

import credit.trace.chain.Address
import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.AtRiskPosition
import credit.trace.domain.model.Attestation
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.DecayEntry
import credit.trace.domain.model.Liquidation
import credit.trace.domain.model.LiquidationStats
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LpPosition
import credit.trace.domain.model.LpTransaction
import credit.trace.domain.model.MarketDepth
import credit.trace.domain.model.NetPosition
import credit.trace.domain.model.PoolStats
import credit.trace.domain.model.RateLimit
import credit.trace.domain.model.Reputation
import credit.trace.domain.model.ScoreEvent
import credit.trace.domain.model.SeriesPoint
import credit.trace.domain.model.ThemeMode
import credit.trace.domain.model.TierTerms
import credit.trace.domain.model.VaultTerms
import credit.trace.domain.model.VolumeBar
import credit.trace.domain.model.YieldBar
import kotlinx.coroutines.flow.Flow

interface PoolRepository {
    fun stats(): Flow<PoolStats>
    fun atRisk(): Flow<List<AtRiskPosition>>
    fun liveActivity(): Flow<List<ActivityItem>>
    fun volume(days: Int = 30): Flow<List<VolumeBar>>
    fun depth(): Flow<MarketDepth>

    /** Credit limit and rate per tier. */
    fun tierTerms(): Flow<List<TierTerms>>
}

/**
 * Liquidation history.
 *
 * Its own interface rather than more methods on [PoolRepository]: only the Liquidations screen
 * needs it, and folding it in would hand every dashboard ViewModel an API it never calls.
 */
interface LiquidationRepository {
    fun stats(): Flow<LiquidationStats>
    fun recent(): Flow<List<Liquidation>>
}

interface LoanRepository {
    fun activeLoans(wallet: Address): Flow<List<Loan>>
    fun loanHistory(wallet: Address): Flow<List<Loan>>
    fun loan(id: String): Flow<Loan?>
    fun creditLine(wallet: Address): Flow<CreditLine>
    fun rateLimit(wallet: Address): Flow<RateLimit>
}

interface ReputationRepository {
    fun reputation(wallet: Address): Flow<Reputation>
    fun scoreHistory(wallet: Address, days: Int = 30): Flow<List<SeriesPoint>>
    fun scoreEvents(wallet: Address): Flow<List<ScoreEvent>>
    fun attestations(wallet: Address): Flow<List<Attestation>>
    fun decaySchedule(wallet: Address): Flow<List<DecayEntry>>
}

interface LendingRepository {
    fun position(wallet: Address): Flow<LpPosition>
    fun yieldSeries(days: Int = 7): Flow<List<YieldBar>>
    fun transactions(wallet: Address): Flow<List<LpTransaction>>
    fun vaultTerms(): Flow<VaultTerms>
}

interface PortfolioRepository {
    fun netPosition(wallet: Address): Flow<NetPosition>
    fun netPositionSeries(days: Int = 30): Flow<Triple<List<Float>, List<Float>, List<Float>>>
    fun recentActivity(wallet: Address): Flow<List<ActivityItem>>
}

/**
 *
 * Separated from the repositories so a screen that needs the wallet does not also gain the ability
 * to connect or disconnect one — interface segregation, and it keeps the wallet SDK out of every
 * ViewModel that merely needs an address.
 */
interface SessionRepository {
    fun currentWallet(): Flow<Address?>
}

/**
 * Connecting and disconnecting, kept apart from [SessionRepository] so a screen that reads the
 * address does not also gain the ability to change it.
 */
interface WalletController {
    val connecting: Flow<Boolean>
    suspend fun connect(): Result<Address>
    suspend fun disconnect()
}

/** User preferences that survive restarts. Kept off [SessionRepository]: not every screen should see them. */
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)
}
