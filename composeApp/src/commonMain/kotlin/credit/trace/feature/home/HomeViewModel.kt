package credit.trace.feature.home

import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.AtRiskPosition
import credit.trace.domain.model.PoolStats
import credit.trace.domain.model.VolumeBar
import credit.trace.domain.repository.PoolRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

/** Everything the dashboard draws, in one immutable snapshot. */
data class HomeUiState(
    val stats: PoolStats,
    val atRisk: List<AtRiskPosition>,
    val activity: List<ActivityItem>,
    val volume: List<VolumeBar>,
)

/** What the dashboard can do. One sealed event beats a constructor of eight callbacks. */
sealed interface HomeEvent {
    data object Refresh : HomeEvent
    data class SelectVolumeRange(val index: Int) : HomeEvent
    data class SelectAtRiskTab(val index: Int) : HomeEvent
    data object ToggleHealth : HomeEvent
}

/**
 * Depends on [PoolRepository], the interface — not on Ktor, not on `SampleData`, not on a
 * singleton. That is what makes it unit-testable against a fake and what lets the same ViewModel
 * run unchanged once the raw-WS gateway replaces the in-memory data.
 *
 * Purely visual state (which chart range is selected) lives here rather than in `remember`, so it
 * survives configuration change alongside the data it annotates.
 */
class HomeViewModel(
    private val pool: PoolRepository,
) : TcViewModel<HomeUiState>() {

    private val _volumeRange = MutableStateFlow(1)
    val volumeRange: StateFlow<Int> = _volumeRange.asStateFlow()

    private val _atRiskTab = MutableStateFlow(0)
    val atRiskTab: StateFlow<Int> = _atRiskTab.asStateFlow()

    private val _healthExpanded = MutableStateFlow(false)
    val healthExpanded: StateFlow<Boolean> = _healthExpanded.asStateFlow()

    override fun source(): Flow<HomeUiState> = combine(
        pool.stats(),
        pool.atRisk(),
        pool.liveActivity(),
        pool.volume(),
        ::HomeUiState,
    )

    fun onEvent(event: HomeEvent) = when (event) {
        HomeEvent.Refresh -> refresh()
        is HomeEvent.SelectVolumeRange -> _volumeRange.value = event.index
        is HomeEvent.SelectAtRiskTab -> _atRiskTab.value = event.index
        HomeEvent.ToggleHealth -> _healthExpanded.value = !_healthExpanded.value
    }
}
