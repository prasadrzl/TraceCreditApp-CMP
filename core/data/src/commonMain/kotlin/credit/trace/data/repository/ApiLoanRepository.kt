package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.LoanRepository
import kotlinx.coroutines.flow.Flow

class ApiLoanRepository(
    private val positions: PositionsService,
    private val portfolio: PortfolioCache,
    private val score: ScoreService,
    private val config: PoolConfigCache,
    private val socket: ProtocolSocket,
    private val connection: ConnectionMonitor,
) : LoanRepository {

    override fun activeLoans(wallet: Address): Flow<List<Loan>> =
        pollOn(socket.walletChanged, connection, "loan.activeLoans", RefetchIntervals.FAST) {
            portfolio.get(wallet).activeLoans.map { it.toDomain() }
        }

    override fun loanHistory(wallet: Address): Flow<List<Loan>> =
        poll(connection, "loan.loanHistory", RefetchIntervals.SLOW) {
            portfolio.get(wallet).let { it.activeLoans + it.historicalLoans }.map { it.toDomain() }
        }

    override fun loan(id: String): Flow<Loan?> = poll(connection, "loan.loan", RefetchIntervals.FAST) {
        positions.loan(id.removePrefix("#")).toDomain()
    }

    /** From /portfolio, not /credit: the chain-backed endpoint carries no tier or rate. */
    override fun creditLine(wallet: Address): Flow<CreditLine> =
        pollOn(socket.walletChanged, connection, "loan.creditLine", RefetchIntervals.FAST) {
            portfolio.get(wallet).toCreditLine(config.get())
        }

    override fun rateLimit(wallet: Address): Flow<RateLimit> =
        poll(connection, "loan.rateLimit", RefetchIntervals.FAST) {
            score.profile(wallet.value).toRateLimit()
        }
}
