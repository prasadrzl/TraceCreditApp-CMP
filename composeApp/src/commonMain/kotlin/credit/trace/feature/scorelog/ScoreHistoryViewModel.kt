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

data class ScoreLogUiState(
    val reputation: Reputation,
    val trend: List<SeriesPoint>,
    val events: List<ScoreEvent>,
    val filter: ScoreFilter,
) {
    val visible: List<ScoreEvent> get() = events.filter(filter::matches)

    /**
     * The newest scored event — what the pinned trend readout describes.
     *
     * Taken from the event log rather than the trend series: the series carries scores but not the
     * delta that produced them, and a readout without the delta says nothing a reader can act on.
     */
    val latestEvent: ScoreEvent? get() = events.maxByOrNull { it.occurredAt }
}

enum class ScoreFilter(private val kinds: Set<SignalKind>?) {
    ALL(null),
    REPAYMENTS(setOf(SignalKind.REPAYMENT)),
    ATTESTATIONS(setOf(SignalKind.ATTESTATION, SignalKind.GOVERNANCE)),
    PENALTIES(setOf(SignalKind.PENALTY)),
    DECAY(setOf(SignalKind.DECAY)),
    ;

    fun matches(event: ScoreEvent): Boolean = kinds == null || event.kind in kinds
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScoreHistoryViewModel(private val reputation: ReputationRepository, private val session: SessionRepository) :
    TcViewModel<ScoreLogUiState>() {

    private val filter = MutableStateFlow(ScoreFilter.ALL)
    val selectedFilter: StateFlow<ScoreFilter> = filter.asStateFlow()

    override fun source(): Flow<ScoreLogUiState> = session.scoped { address ->
        combine(
            reputation.reputation(address),
            // 90 days — the log's window is deliberately wider than the Reputation tab's 30.
            reputation.scoreHistory(address, days = 90),
            reputation.scoreEvents(address),
            filter,
            ::ScoreLogUiState,
        )
    }

    fun selectFilter(value: ScoreFilter) {
        filter.value = value
    }
}
