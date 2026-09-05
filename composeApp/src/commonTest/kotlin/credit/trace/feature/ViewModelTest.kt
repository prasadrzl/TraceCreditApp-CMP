package credit.trace.feature

import app.cash.turbine.test
import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.LoanState
import credit.trace.domain.model.RateLimit
import credit.trace.domain.model.Reputation
import credit.trace.domain.model.Tier
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.data.repository.FakeLoanRepository
import credit.trace.data.repository.FakePoolRepository
import credit.trace.data.repository.FakeReputationRepository
import credit.trace.data.repository.FakeSessionRepository
import credit.trace.domain.sample.SampleData
import credit.trace.feature.borrow.BorrowEvent
import credit.trace.feature.borrow.BorrowUiState
import credit.trace.feature.borrow.BorrowViewModel
import credit.trace.feature.history.HistoryFilter
import credit.trace.feature.history.HistoryUiState
import credit.trace.feature.history.HistoryViewModel
import credit.trace.feature.home.HomeEvent
import credit.trace.feature.home.HomeUiState
import credit.trace.feature.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the refactor was for.
 *
 * None of this was reachable before: the screens read a global `PreviewData` object, so there was
 * no seam to substitute data at and nothing to assert against. Each test here constructs a
 * ViewModel with fakes, drives it, and checks what the screen would render — no Compose runtime,
 * no emulator, no network.
 */
class ViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    // ── The load cycle ────────────────────────────────────────────────────────

    @Test
    fun starts_loading_then_emits_content() = runTest {
        val vm = HomeViewModel(FakePoolRepository())
        vm.uiState.test {
            assertEquals(UiState.Loading, awaitItem())
            val content = awaitItem()
            assertTrue(content is UiState.Content<HomeUiState>)
            assertEquals(SampleData.poolStats.tvl, content.data.stats.tvl)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * The catch that turns a dropped connection into a retry button rather than a crash. This is
     * the case that is easiest to forget and hardest to notice until it happens to a user.
     */
    @Test
    fun a_failing_repository_becomes_an_error_state_not_a_crash() = runTest {
        val vm = HomeViewModel(object : PoolRepository by FakePoolRepository() {
            override fun stats(): Flow<credit.trace.domain.model.PoolStats> =
                flow { throw IllegalStateException("socket closed") }
        })
        vm.uiState.test {
            assertEquals(UiState.Loading, awaitItem())
            val error = awaitItem()
            assertTrue(error is UiState.Error)
            assertEquals("socket closed", error.message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun visual_state_is_held_across_the_load_and_updated_by_events() = runTest {
        val vm = HomeViewModel(FakePoolRepository())
        assertEquals(1, vm.volumeRange.value)
        vm.onEvent(HomeEvent.SelectVolumeRange(2))
        assertEquals(2, vm.volumeRange.value)
        vm.onEvent(HomeEvent.ToggleHealth)
        assertTrue(vm.healthExpanded.value)
    }

    // ── Borrow validation: a lending rule, tested as one ───────────────────────

    private fun borrowVm(
        available: String = "2120",
        dailyLimit: String = "2500",
        dailyUsed: String = "500",
        frozen: Boolean = false,
    ): BorrowViewModel {
        val line = CreditLine(
            limit = Usdc.ofUnits("5000"),
            used = Usdc.ofUnits("2880"),
            available = Usdc.ofUnits(available),
            interestRateBps = 1400,
            tier = Tier.GOLD,
            frozen = frozen,
        )
        val limit = RateLimit(Usdc.ofUnits(dailyUsed), Usdc.ofUnits(dailyLimit), "18h 22m")
        val loans = object : LoanRepository by FakeLoanRepository() {
            override fun creditLine(wallet: Address) = flow { emit(line) }
            override fun rateLimit(wallet: Address) = flow { emit(limit) }
        }
        return BorrowViewModel(loans, FakeReputationRepository(), FakeSessionRepository())
    }

    private suspend fun BorrowViewModel.stateNow(): BorrowUiState {
        var result: BorrowUiState? = null
        uiState.test {
            skipItems(1)
            result = (awaitItem() as UiState.Content<BorrowUiState>).data
            cancelAndIgnoreRemainingEvents()
        }
        return assertNotNull(result)
    }

    @Test
    fun an_amount_within_credit_and_rate_limit_validates() = runTest {
        val vm = borrowVm()
        val state = vm.stateNow()
        vm.onEvent(BorrowEvent.AmountChanged("500"))
        assertNull(vm.validate(state))
    }

    @Test
    fun an_amount_above_available_credit_is_rejected() = runTest {
        val vm = borrowVm(available = "2120")
        val state = vm.stateNow()
        vm.onEvent(BorrowEvent.AmountChanged("3000"))
        assertEquals("Above your available credit", vm.validate(state))
    }

    /** The rate limit binds before the credit line does, and must say so. */
    @Test
    fun an_amount_within_credit_but_above_todays_rate_limit_is_rejected() = runTest {
        val vm = borrowVm(available = "5000", dailyLimit = "2500", dailyUsed = "500")
        val state = vm.stateNow()
        vm.onEvent(BorrowEvent.AmountChanged("2100"))
        assertEquals(
            "Above today's rate limit — resets in 18h 22m",
            vm.validate(state),
            "2,100 fits the credit line but not the 2,000 left today",
        )
    }

    @Test
    fun a_frozen_credit_line_rejects_any_amount() = runTest {
        val vm = borrowVm(frozen = true)
        val state = vm.stateNow()
        vm.onEvent(BorrowEvent.AmountChanged("1"))
        assertEquals("Your credit line is frozen", vm.validate(state))
    }

    @Test
    fun zero_and_non_numeric_input_do_not_produce_a_spurious_error() = runTest {
        val vm = borrowVm()
        val state = vm.stateNow()
        vm.onEvent(BorrowEvent.AmountChanged(""))
        assertNull(vm.validate(state), "an empty field is not yet an error")
        vm.onEvent(BorrowEvent.AmountChanged("0"))
        assertEquals("Enter an amount above \$0", vm.validate(state))
    }

    @Test
    fun the_amount_field_rejects_letters_but_keeps_a_decimal_point() = runTest {
        val vm = borrowVm()
        vm.onEvent(BorrowEvent.AmountChanged("1a2.5b"))
        assertEquals("12.5", vm.amount.value)
    }

    @Test
    fun max_resolves_against_the_live_credit_line() = runTest {
        val vm = borrowVm(available = "2120")
        vm.stateNow()
        vm.onEvent(BorrowEvent.PresetSelected(3))
        assertEquals("2120", vm.amount.value)
    }

    // ── History filtering ─────────────────────────────────────────────────────

    @Test
    fun each_filter_selects_only_its_own_loans() = runTest {
        val vm = HistoryViewModel(FakeLoanRepository(), FakeSessionRepository())
        vm.uiState.test {
            skipItems(1)
            val all = (awaitItem() as UiState.Content<HistoryUiState>).data
            assertEquals(all.loans.size, all.visible.size, "ALL filters nothing out")

            val active = all.copy(filter = HistoryFilter.ACTIVE)
            assertTrue(active.visible.all { it.state == LoanState.ACTIVE })

            val grace = all.copy(filter = HistoryFilter.GRACE)
            assertTrue(grace.visible.all { it.state == LoanState.GRACE })

            // Defaulted covers liquidation too — they are the same outcome to a borrower.
            val defaulted = all.copy(filter = HistoryFilter.DEFAULTED)
            assertTrue(
                defaulted.visible.all {
                    it.state == LoanState.DEFAULTED || it.state == LoanState.LIQUIDATED
                },
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun history_totals_are_derived_from_the_same_list_the_screen_shows() = runTest {
        val vm = HistoryViewModel(FakeLoanRepository(), FakeSessionRepository())
        vm.uiState.test {
            skipItems(1)
            val state = (awaitItem() as UiState.Content<HistoryUiState>).data
            val summed = state.loans.fold(Usdc.ZERO) { acc, l -> Usdc(acc.raw + l.principal.raw) }
            assertEquals(summed, state.totalBorrowed)
            assertEquals(state.loans.sumOf { it.scoreDelta ?: 0 }, state.scoreFromLoans)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
