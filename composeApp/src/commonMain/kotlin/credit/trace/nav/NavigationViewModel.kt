package credit.trace.nav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import credit.trace.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where the app is: a tab, plus whatever has been pushed over it, top last. */
data class NavState(
    val tab: TopLevelTab = TopLevelTab.HOME,
    val stack: List<Route> = emptyList(),
    val moreOpen: Boolean = false,
    /** Null until the session has been checked, so the first frame is neither screen. */
    val onboarded: Boolean? = null,
) {
    val pushed: Route? get() = stack.lastOrNull()
    val isPushed: Boolean get() = stack.isNotEmpty()
    val openLoanId: String? get() = (pushed as? Route.LoanDetail)?.loanId
}

/**
 * Owns navigation, so routes are typed and the transitions are testable.
 *
 * The graph is a tab bar plus one pushed screen, which is why this is a small state machine
 * rather than a NavHost. Onboarding shows when there is no wallet; completing it is explicit
 * because the flow continues past the connect step.
 */
class NavigationViewModel(
    session: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(NavState())
    val state: StateFlow<NavState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val hasWallet = session.currentWallet().first() != null
            _state.update { it.copy(onboarded = hasWallet) }
        }
    }

    fun selectTab(tab: TopLevelTab) = _state.update { it.copy(tab = tab, stack = emptyList(), moreOpen = false) }

    /** Re-pushing the top route is a no-op, so a double tap cannot stack duplicates. */
    fun push(route: Route) = _state.update {
        if (it.pushed == route) it.copy(moreOpen = false) else it.copy(stack = it.stack + route, moreOpen = false)
    }

    fun openLoan(id: String) = push(Route.LoanDetail(id))

    fun back() = _state.update { it.copy(stack = it.stack.dropLast(1)) }

    fun openMore() = _state.update { it.copy(moreOpen = true) }

    fun closeMore() = _state.update { it.copy(moreOpen = false) }

    fun completeOnboarding() = _state.update { it.copy(onboarded = true) }
}
