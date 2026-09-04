package credit.trace.feature.scorelog

import credit.trace.domain.model.Reputation
import credit.trace.domain.model.ScoreEvent
import credit.trace.domain.model.SeriesPoint
import credit.trace.domain.model.SignalKind
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest

data class ScoreLogUiState(
    val reputation: Reputation,
    val trend: List<SeriesPoint>,
    val events: List<ScoreEvent>,
    val filter: ScoreFilter,
) {
    val visible: List<ScoreEvent> get() = events.filter(filter::matches)
}

enum class ScoreFilter(val label: String, private val kinds: Set<SignalKind>?) {
    ALL("All", null),
    REPAYMENTS("Repayments", setOf(SignalKind.REPAYMENT)),
    ATTESTATIONS("Attestations", setOf(SignalKind.ATTESTATION, SignalKind.GOVERNANCE)),
    PENALTIES("Penalties", setOf(SignalKind.PENALTY)),
    DECAY("Decay", setOf(SignalKind.DECAY));

    fun matches(event: ScoreEvent): Boolean = kinds == null || event.kind in kinds
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScoreHistoryViewModel(
    private val reputation: ReputationRepository,
    private val session: SessionRepository,
) : TcViewModel<ScoreLogUiState>() {

    private val filter = MutableStateFlow(ScoreFilter.ALL)
    val selectedFilter: StateFlow<ScoreFilter> = filter.asStateFlow()

    override fun source(): Flow<ScoreLogUiState> =
        session.currentWallet().filterNotNull().flatMapLatest { address ->
            combine(
                reputation.reputation(address),
                // 90 days — the log's window is deliberately wider than the Reputation tab's 30.
                reputation.scoreHistory(address, days = 90),
                reputation.scoreEvents(address),
                filter,
                ::ScoreLogUiState,
            )
        }

    fun selectFilter(value: ScoreFilter) { filter.value = value }
}
