package credit.trace.domain.usecase

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.domain.model.CreditHistory
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.RateLimit
import credit.trace.domain.model.SbtToken
import credit.trace.domain.model.SignalKind
import credit.trace.domain.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** These are the rules that used to sit in a ViewModel and a repository, now testable on their own. */
class ValidateBorrowAmountTest {

    private val validate = ValidateBorrowAmount()

    private fun credit(available: String = "2120", frozen: Boolean = false) = CreditLine(
        limit = Usdc.ofUnits("5000"),
        used = Usdc.ofUnits("2880"),
        available = Usdc.ofUnits(available),
        interestRateBps = 1400,
        tier = Tier.GOLD,
        frozen = frozen,
    )

    private fun rateLimit(used: String = "500", daily: String = "2500") =
        RateLimit(Usdc.ofUnits(used), Usdc.ofUnits(daily))

    @Test
    fun an_amount_within_both_limits_passes() {
        assertNull(validate("500", credit(), rateLimit()))
    }

    @Test
    fun nothing_typed_is_not_yet_an_error() {
        assertNull(validate("", credit(), rateLimit()))
        assertNull(validate("abc", credit(), rateLimit()))
    }

    @Test
    fun zero_is_rejected() {
        assertIs<BorrowRejection.ZeroOrLess>(validate("0", credit(), rateLimit()))
    }

    @Test
    fun a_frozen_line_rejects_before_any_limit_is_checked() {
        assertIs<BorrowRejection.CreditFrozen>(validate("1", credit(frozen = true), rateLimit()))
    }

    @Test
    fun above_available_credit_reports_what_is_available() {
        val rejection = validate("3000", credit(available = "2120"), rateLimit())
        assertIs<BorrowRejection.AboveCredit>(rejection)
        assertEquals(Usdc.ofUnits("2120"), rejection.available)
    }

    /** The rate limit binds first when it is tighter than the credit line. */
    @Test
    fun the_daily_limit_binds_before_the_credit_line() {
        val rejection = validate("2100", credit(available = "5000"), rateLimit(used = "500", daily = "2500"))
        assertIs<BorrowRejection.AboveRateLimit>(rejection)
        assertEquals(Usdc.ofUnits("2000"), rejection.remaining, "2,500 daily less 500 already used")
    }

    @Test
    fun exactly_the_remaining_amount_is_allowed() {
        assertNull(validate("2000", credit(available = "5000"), rateLimit(used = "500", daily = "2500")))
    }
}

class FoldSignalsTest {

    private val fold = FoldSignals()

    private fun event(type: String, delta: Int, label: String = "", source: String = "") =
        SignalInput(type = type, label = label, sourceType = source, delta = delta)

    @Test
    fun events_group_by_type_and_sum() {
        val signals = fold(
            listOf(
                event("ON_TIME_REPAYMENT", 22, "On-time repayment"),
                event("ON_TIME_REPAYMENT", 22, "On-time repayment"),
                event("LATE_REPAYMENT", -50, "Late repayment", "Penalty"),
            ),
        )
        val repayment = signals.first { it.kind == SignalKind.REPAYMENT }
        assertEquals(44, repayment.points)
        assertTrue(repayment.label.endsWith("(×2)"))
        assertEquals(1f, signals.first { it.kind == SignalKind.PENALTY }.magnitude)
        assertEquals(0.88f, repayment.magnitude)
    }

    @Test
    fun a_type_that_nets_to_zero_is_dropped() {
        assertTrue(fold(listOf(event("X", 20), event("X", -20))).isEmpty())
    }

    @Test
    fun late_repayment_is_a_penalty_despite_containing_repayment() {
        assertEquals(SignalKind.PENALTY, signalKind("LATE_REPAYMENT", "Penalty"))
        assertEquals(SignalKind.REPAYMENT, signalKind("ON_TIME_REPAYMENT"))
        assertEquals(SignalKind.GOVERNANCE, signalKind("DAO_VOTE"))
    }

    @Test
    fun an_empty_log_folds_to_nothing_rather_than_dividing_by_zero() {
        assertTrue(fold(emptyList()).isEmpty())
    }
}

class BuildReputationTest {

    private val build = BuildReputation()
    private val wallet = Address("0x" + "0".repeat(40))
    private val sbt = SbtToken("#1", null, Usdc.ZERO)
    private val history = CreditHistory(0, 0, 0, 0, null)
    private val twoDaysAgo = Instant.fromEpochSeconds(1_700_000_000)

    private fun build(score: Int, trend: List<Int>, deltas: List<Int>) = build(
        wallet = wallet, score = score, tier = Tier.of(score), trend = trend,
        signals = emptyList(), deltas = deltas, sbt = sbt, history = history,
        lastActivityAt = twoDaysAgo,
    )

    @Test
    fun change_is_measured_against_the_oldest_point_in_the_trend() {
        assertEquals(78, build(590, listOf(512, 540, 590), emptyList()).change30d)
    }

    @Test
    fun an_empty_trend_reports_no_change_rather_than_the_whole_score() {
        assertEquals(0, build(590, emptyList(), emptyList()).change30d)
    }

    @Test
    fun peak_includes_the_current_score() {
        assertEquals(680, build(590, listOf(512, 680, 590), emptyList()).peakScore)
        assertEquals(700, build(700, listOf(512, 680), emptyList()).peakScore, "today can be the peak")
    }

    @Test
    fun base_score_is_the_score_less_every_signal() {
        val reputation = build(590, listOf(512), listOf(310, 48, -50, 20))
        assertEquals(262, reputation.baseScore)
        assertEquals(4, reputation.signalCount)
    }

    @Test
    fun last_activity_overrides_whatever_the_history_carried() {
        assertEquals(twoDaysAgo, build(590, listOf(512), emptyList()).history.lastActivityAt)
    }
}
