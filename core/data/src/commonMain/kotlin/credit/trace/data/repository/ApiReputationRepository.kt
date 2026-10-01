package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.usecase.BuildReputation
import credit.trace.domain.usecase.FoldSignals
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class ApiReputationRepository(
    private val score: ScoreService,
    private val portfolio: PortfolioCache,
    private val attestation: AttestationService,
    private val config: PoolConfigCache,
    private val foldSignals: FoldSignals,
    private val buildReputation: BuildReputation,
    private val connection: ConnectionMonitor,
) : ReputationRepository {

    override fun reputation(wallet: Address): Flow<Reputation> =
        poll(connection, "reputation.reputation", RefetchIntervals.SLOW) {
            coroutineScope {
                val summaryJob = async { portfolio.get(wallet) }
                val profileJob = async { runCatching { score.profile(wallet.value) }.getOrNull() }
                val eventsJob =
                    async { runCatching { score.events(wallet.value, limit = 100) }.getOrDefault(emptyList()) }

                val summary = summaryJob.await()
                val profile = profileJob.await()
                val events = eventsJob.await()
                val cfg = config.get()
                val trend = summary.scoreTrend.sortedBy { it.date }

                buildReputation(
                    wallet = wallet,
                    score = summary.score,
                    tier = summary.tier.toDomain(),
                    trend = trend.map { it.score },
                    signals = foldSignals(events.toSignalInputs()),
                    deltas = events.map { it.delta },
                    sbt = SbtToken(
                        tokenId = profile?.sbtTokenId?.let { "#$it" },
                        // No mint timestamp is exposed; the profile row is created at mint.
                        mintedAt = if (summary.sbtMinted) profile?.createdAt?.parseIso() else null,
                        stake = Usdc.ofUnits((cfg?.sbtStakeUsdc ?: 0).toString()),
                        minted = summary.sbtMinted,
                        unlockDelayDays = cfg?.sbtUnlockDays ?: 30,
                    ),
                    history = CreditHistory(
                        loansTotal = summary.activeLoans.size + summary.historicalLoans.size,
                        repaidOnTime = summary.historicalLoans.count { it.status.toLoanState() == LoanState.REPAID },
                        defaults = summary.historicalLoans.count {
                            it.status.toLoanState().let { s -> s == LoanState.DEFAULTED || s == LoanState.LIQUIDATED }
                        },
                        activeLoans = summary.activeLoans.size,
                        lastActivityAt = null,
                    ),
                    lastActivityAt = summary.recentEvents.firstOrNull()?.occurredAt?.parseIso(),
                )
            }
        }

    /** The portfolio trend is the DB-backed series; /score/:wallet/history is chain-backed and sparse. */
    override fun scoreHistory(wallet: Address, days: Int): Flow<List<SeriesPoint>> =
        poll(connection, "reputation.scoreHistory", RefetchIntervals.SLOW) {
            val trend = portfolio.get(wallet).scoreTrend.trendToSeries()
            trend.ifEmpty { score.history(wallet.value, limit = days).toSeries() }.takeLast(days)
        }

    override fun scoreEvents(wallet: Address): Flow<List<ScoreEvent>> =
        poll(connection, "reputation.scoreEvents", RefetchIntervals.SLOW) {
            score.events(wallet.value).map { it.toScoreEvent() }
        }

    override fun attestations(wallet: Address): Flow<List<Attestation>> =
        poll(connection, "reputation.attestations", RefetchIntervals.SLOW) {
            coroutineScope {
                val cfg = async { runCatching { attestation.config() }.getOrNull() }
                attestation.history(wallet.value).toDomain(cfg.await())
            }
        }

    override fun decaySchedule(wallet: Address): Flow<List<DecayEntry>> =
        poll(connection, "reputation.decaySchedule", RefetchIntervals.SLOW) {
            score.decay(wallet.value).map { it.toDomain() }
        }
}
