package credit.trace.domain.model

import credit.trace.chain.Usdc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The derived values, which are the reason these models exist.
 *
 * Every one of these was previously a literal written into a layout — `0.945f` for the tier rail,
 * `"57.6%"` for credit used — so the arithmetic was unverifiable and drifted between screens.
 */
class ModelsTest {

    private fun loan(
        principal: String,
        interest: String = "0",
        repaid: String = "0",
        state: LoanState = LoanState.ACTIVE,
    ) = Loan(
        id = "#1",
        state = state,
        principal = Usdc.ofUnits(principal),
        accruedInterest = Usdc.ofUnits(interest),
        repaid = Usdc.ofUnits(repaid),
        tier = Tier.GOLD,
        interestRateBps = 1400,
        deadline = Instant.fromEpochSeconds(0),
    )

    @Test
    fun outstanding_is_principal_plus_interest_less_repaid() {
        assertEquals(Usdc.ofUnits("2423.04"), loan("2400", interest = "23.04").outstanding)
        assertEquals(Usdc.ofUnits("400"), loan("1000", interest = "0", repaid = "600").outstanding)
    }

    @Test
    fun repaid_fraction_is_clamped_and_survives_a_zero_principal() {
        assertEquals(0.5f, loan("1000", repaid = "500").repaidFraction)
        assertEquals(1f, loan("1000", repaid = "4000").repaidFraction, "must not exceed the rail")
        assertEquals(0f, loan("0").repaidFraction, "a zero principal must not divide by zero")
    }

    @Test
    fun only_grace_and_default_need_attention() {
        assertTrue(loan("100", state = LoanState.GRACE).needsAttention)
        assertTrue(loan("100", state = LoanState.DEFAULTED).needsAttention)
        assertFalse(loan("100", state = LoanState.ACTIVE).needsAttention)
        assertFalse(loan("100", state = LoanState.REPAID).needsAttention)
    }

    @Test
    fun settled_loans_are_repaid_or_liquidated() {
        assertTrue(loan("100", state = LoanState.REPAID).isSettled)
        assertTrue(loan("100", state = LoanState.LIQUIDATED).isSettled)
        // A default is not settled — it is still owed, which is why it still shows a Repay bar.
        assertFalse(loan("100", state = LoanState.DEFAULTED).isSettled)
    }

    @Test
    fun credit_used_fraction_matches_the_canonical_figures() {
        val line = CreditLine(
            limit = Usdc.ofUnits("5000"),
            used = Usdc.ofUnits("2880"),
            available = Usdc.ofUnits("2120"),
            interestRateBps = 1400,
            tier = Tier.GOLD,
        )
        assertEquals(0.576f, line.usedFraction)
    }

    @Test
    fun tier_is_derived_from_score_at_every_boundary() {
        assertEquals(Tier.BRONZE, Tier.of(0))
        assertEquals(Tier.BRONZE, Tier.of(200))
        assertEquals(Tier.SILVER, Tier.of(201))
        assertEquals(Tier.GOLD, Tier.of(590))
        assertEquals(Tier.PLATINUM, Tier.of(601))
        assertEquals(Tier.DIAMOND, Tier.of(1000))
    }

    @Test
    fun diamond_is_the_top_of_the_ladder() {
        assertEquals(Tier.PLATINUM, Tier.GOLD.next)
        assertNull(Tier.DIAMOND.next, "nothing above Diamond, so the UI must show no 'next tier'")
    }

    private fun reputation(score: Int) = Reputation(
        wallet = credit.trace.chain.Address("0x" + "0".repeat(40)),
        score = score, tier = Tier.of(score),
        change30d = 0, peakScore = score, signalCount = 0, baseScore = 0,
        signals = listOf(
            ScoreSignal("good", "", 310, 1.0f, SignalKind.REPAYMENT),
            ScoreSignal("bad", "", -50, 0.16f, SignalKind.PENALTY),
        ),
        sbt = SbtToken("#1", null, Usdc.ZERO),
        history = CreditHistory(0, 0, 0, 0, null),
    )

    @Test
    fun tier_progress_is_position_within_the_current_tier() {
        // 590 through Gold's 401..600 is 189/199. The screens used to hard-code 0.945f here,
        // which assumed the tier ended at 601 rather than 600 — close enough to look right and
        // wrong enough to be worth deriving.
        assertEquals(0.9497487f, reputation(590).tierProgress, absoluteTolerance = 1e-6f)
        assertEquals(0f, reputation(401).tierProgress, "start of a tier is the start of the rail")
        assertEquals(1f, reputation(600).tierProgress, "end of a tier fills the rail")
    }

    @Test
    fun points_to_next_tier_is_never_negative_and_is_zero_at_the_top() {
        assertEquals(11, reputation(590).pointsToNextTier)
        assertEquals(0, reputation(1000).pointsToNextTier, "Diamond has no next tier to reach")
    }

    @Test
    fun net_signal_points_sums_penalties_as_well_as_gains() {
        assertEquals(260, reputation(590).netSignalPoints)
    }

    @Test
    fun rate_limit_fraction_survives_a_zero_limit() {
        val unlimited = RateLimit(Usdc.ofUnits("500"), Usdc.ZERO)
        assertEquals(0f, unlimited.usedFraction)
        assertEquals(0.2f, RateLimit(Usdc.ofUnits("500"), Usdc.ofUnits("2500")).usedFraction)
    }

    @Test
    fun pool_is_below_kink_until_it_is_not() {
        fun stats(util: Int) = PoolStats(
            tvl = Usdc.ZERO, borrowed = Usdc.ZERO, available = Usdc.ZERO,
            utilisationBps = util, kinkBps = 7000, capBps = 9000,
            activeBorrowers = 0, averageScore = 0, borrowersByTier = emptyMap(),
        )
        assertTrue(stats(6600).belowKink)
        assertFalse(stats(7000).belowKink, "at the kink is not below it")
        assertEquals(0.66f, stats(6600).utilisation)
    }

    @Test
    fun a_total_borrower_count_below_the_active_one_is_missing_not_smaller() {
        val stats = credit.trace.domain.model.PoolStats(
            tvl = Usdc.ZERO, borrowed = Usdc.ZERO, available = Usdc.ZERO,
            utilisationBps = 0, kinkBps = 7000, capBps = 9000,
            activeBorrowers = 1247, totalBorrowers = 0,
            averageScore = 687, borrowersByTier = emptyMap(),
        )
        assertEquals(1247, stats.knownTotalBorrowers, "an omitted total falls back to the active count")
        assertEquals(1893, stats.copy(totalBorrowers = 1893).knownTotalBorrowers)
    }
}
