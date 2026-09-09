package credit.trace.feature.reputation

import credit.trace.domain.model.Attestation
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.DecayEntry
import credit.trace.domain.model.Reputation
import credit.trace.domain.model.ScoreEvent
import credit.trace.domain.model.TierTerms
import credit.trace.domain.model.SeriesPoint
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.PoolRepository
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

data class ReputationUiState(
    val reputation: Reputation,
    val credit: CreditLine,
    val history: List<SeriesPoint>,
    val events: List<ScoreEvent>,
    val attestations: List<Attestation>,
    val decay: List<DecayEntry>,
    val tierTerms: List<TierTerms>,
) {
    /** What the next tier unlocks, from /pool/config. */
    val nextTierTerms: TierTerms? get() = reputation.tier.next?.let { next -> tierTerms.firstOrNull { it.tier == next } }
}

sealed interface ReputationEvent {
    data object Refresh : ReputationEvent
    data class SelectTab(val index: Int) : ReputationEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReputationViewModel(
    private val reputation: ReputationRepository,
    private val loans: LoanRepository,
    private val pool: PoolRepository,
    session: SessionRepository,
) : TcViewModel<ReputationUiState>() {

    private val wallet = session.currentWallet().filterNotNull()

    private val _tab = MutableStateFlow(0)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    override fun source(): Flow<ReputationUiState> = wallet.flatMapLatest { address ->
        // combine() tops out at five flows; the split is "your score" and "what backs it".
        val score = combine(
            reputation.reputation(address),
            loans.creditLine(address),
            reputation.scoreHistory(address),
            ::Triple,
        )
        val evidence = combine(
            reputation.scoreEvents(address),
            reputation.attestations(address),
            reputation.decaySchedule(address),
            ::Triple,
        )
        combine(score, evidence, pool.tierTerms()) { (rep, credit, history), (events, attestations, decay), tiers ->
            ReputationUiState(rep, credit, history, events, attestations, decay, tiers)
        }
    }

    fun onEvent(event: ReputationEvent) = when (event) {
        ReputationEvent.Refresh -> refresh()
        is ReputationEvent.SelectTab -> _tab.value = event.index
    }
}
