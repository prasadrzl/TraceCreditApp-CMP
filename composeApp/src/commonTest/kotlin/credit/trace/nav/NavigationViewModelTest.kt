package credit.trace.nav

import credit.trace.chain.Address
import credit.trace.domain.repository.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun session(wallet: Address?) = object : SessionRepository {
        override fun currentWallet(): Flow<Address?> = flowOf(wallet)
    }

    @Test
    fun a_connected_wallet_skips_onboarding() = runTest {
        val vm = NavigationViewModel(session(Address("0x" + "1".repeat(40))))
        advanceUntilIdle()
        assertEquals(true, vm.state.value.onboarded)
    }

    @Test
    fun no_wallet_shows_onboarding_and_completing_it_is_explicit() = runTest {
        val vm = NavigationViewModel(session(null))
        advanceUntilIdle()
        assertEquals(false, vm.state.value.onboarded)
        vm.completeOnboarding()
        assertEquals(true, vm.state.value.onboarded)
    }

    @Test
    fun onboarded_is_undecided_before_the_session_is_read() {
        assertNull(NavigationViewModel(session(null)).state.value.onboarded, "no flash of either screen")
    }

    @Test
    fun selecting_a_tab_pops_whatever_was_pushed() = runTest {
        val vm = NavigationViewModel(session(null))
        vm.push(Route.Markets)
        assertTrue(vm.state.value.isPushed)
        vm.selectTab(TopLevelTab.LEND)
        assertEquals(TopLevelTab.LEND, vm.state.value.tab)
        assertFalse(vm.state.value.isPushed)
    }

    @Test
    fun opening_a_loan_pushes_a_typed_route_the_sticky_bar_can_read() = runTest {
        val vm = NavigationViewModel(session(null))
        vm.openLoan("#42")
        assertEquals("#42", vm.state.value.openLoanId)
        vm.back()
        assertNull(vm.state.value.openLoanId)
    }

    @Test
    fun the_more_sheet_closes_when_a_destination_is_chosen() = runTest {
        val vm = NavigationViewModel(session(null))
        vm.openMore()
        assertTrue(vm.state.value.moreOpen)
        vm.push(Route.History)
        assertFalse(vm.state.value.moreOpen)
        assertEquals(Route.History, vm.state.value.pushed)
    }

    @Test
    fun back_from_a_loan_returns_to_the_screen_it_was_opened_from() = runTest {
        val vm = NavigationViewModel(session(null))
        vm.push(Route.History)
        vm.openLoan("#42")
        assertEquals("#42", vm.state.value.openLoanId)
        vm.back()
        assertEquals(Route.History, vm.state.value.pushed, "History, not the tab")
        vm.back()
        assertFalse(vm.state.value.isPushed)
    }

    @Test
    fun pushing_the_current_route_again_does_not_stack_it() = runTest {
        val vm = NavigationViewModel(session(null))
        vm.push(Route.Markets)
        vm.push(Route.Markets)
        assertEquals(1, vm.state.value.stack.size)
    }
}
