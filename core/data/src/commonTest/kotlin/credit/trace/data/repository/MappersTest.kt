@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Usdc
import credit.trace.data.AtRiskDto
import credit.trace.data.LoanDto
import credit.trace.data.PortfolioDto
import credit.trace.data.ScoreBucketDto
import credit.trace.data.ScoreDistributionDto
import credit.trace.data.ScoreEventDto
import credit.trace.data.TierDto
import credit.trace.domain.model.LoanState
import credit.trace.domain.model.SignalKind
import credit.trace.domain.model.Tier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class MappersTest {

    private val now = Instant.parse("2026-06-17T12:00:00Z")

    private fun loan(
        status: String = "active",
        due: Instant = now + 5.days,
        principal: String = "2400000000",
        interest: String = "23040000",
    ) = LoanDto(
        loanId = "42",
        borrower = "0x3f2a000000000000000000000000000000004e5f",
        principal = principal,
        accruedInterest = interest,
        totalOwed = "2423040000",
        rateBps = 1400,
        startTime = (now - 25.days).epochSeconds,
        dueTime = due.epochSeconds,
        status = status,
    )

    @Test
    fun raw_amounts_become_exact_usdc() {
        val mapped = loan().toDomain(now)
        assertEquals(Usdc.ofUnits("2400"), mapped.principal)
        assertEquals(Usdc.ofUnits("23.04"), mapped.accruedInterest)
        assertEquals(Usdc.ofUnits("2423.04"), mapped.outstanding)
    }

    @Test
    fun loan_id_gains_a_hash_but_never_two() {
        assertEquals("#42", loan().toDomain(now).id)
        assertEquals("#42", loan().copy(loanId = "#42").toDomain(now).id)
    }

    @Test
    fun api_status_strings_map_to_loan_states() {
        assertEquals(LoanState.ACTIVE, "active".toLoanState())
        assertEquals(LoanState.GRACE, "grace_period".toLoanState())
        assertEquals(LoanState.REPAID, "repaid".toLoanState())
        assertEquals(LoanState.DEFAULTED, "defaulted".toLoanState())
        assertEquals(LoanState.LIQUIDATED, "written_off".toLoanState())
    }

    @Test
    fun remaining_label_counts_down_and_never_goes_negative() {
        assertEquals("5d left", loan(due = now + 5.days).toDomain(now).remainingLabel)
        assertEquals("1d left", loan(due = now + 1.days).toDomain(now).remainingLabel)
        assertEquals("due today", loan(due = now).toDomain(now).remainingLabel)
        assertEquals("3d overdue", loan(due = now - 3.days).toDomain(now).remainingLabel)
    }

    @Test
    fun a_settled_loan_has_no_countdown() {
        assertEquals("Closed", loan(status = "repaid", due = now - 30.days).toDomain(now).remainingLabel)
    }

    @Test
    fun tier_none_is_treated_as_bronze() {
        assertEquals(Tier.BRONZE, TierDto.None.toDomain())
        assertEquals(Tier.DIAMOND, TierDto.Diamond.toDomain())
    }

    @Test
    fun tier_counts_come_from_the_apis_own_grouping() {
        val counts = ScoreDistributionDto(
            buckets = listOf(ScoreBucketDto("0–199", 10)),
            tiers = mapOf("Bronze" to 10, "Gold" to 20, "Diamond" to 2),
        ).toTierCounts()

        assertEquals(10, counts[Tier.BRONZE])
        assertEquals(20, counts[Tier.GOLD])
        assertEquals(0, counts[Tier.SILVER], "an absent tier still renders a row")
        assertEquals(5, counts.size)
    }

    @Test
    fun at_risk_health_percent_becomes_a_health_factor() {
        val position = AtRiskDto(
            borrower = "0x0000000000000000000000000000000616c10387",
            tier = TierDto.Silver, score = 384, debt = "4388000000",
            ltv = 100, threshold = 100, health = 50,
        ).toDomain()

        assertEquals(0.5, position.healthFactor)
        assertTrue(position.critical, "a health factor below 1 is critical")
        assertEquals("100% / 100%", position.ltvLabel)
        assertEquals(Usdc.ofUnits("4388"), position.debt)
    }

    private fun event(type: String, delta: Int, sub: String = "", sourceType: String = "") =
        ScoreEventDto(
            wallet = "0x0", signalType = type, signalSub = sub, source = "Loan #1",
            sourceType = sourceType, delta = delta, scoreAfter = 500 + delta,
            occurredAt = "2026-06-01T00:00:00Z",
        )

    @Test
    fun signals_group_by_type_and_sum_their_deltas() {
        val signals = listOf(
            event("ON_TIME_REPAYMENT", 22, "On-time repayment"),
            event("ON_TIME_REPAYMENT", 22, "On-time repayment"),
            event("LATE_REPAYMENT", -50, "Late repayment", "Penalty"),
        ).toSignals()

        val repayment = signals.first { it.kind == SignalKind.REPAYMENT }
        val penalty = signals.first { it.kind == SignalKind.PENALTY }

        assertEquals(44, repayment.points)
        assertEquals(-50, penalty.points)
        assertTrue(repayment.label.endsWith("(×2)"))
        // Magnitude is relative to the largest absolute contribution, so a penalty reads at full weight.
        assertEquals(1f, penalty.magnitude)
        assertEquals(0.88f, repayment.magnitude)
    }

    @Test
    fun late_repayment_is_a_penalty_not_a_repayment() {
        val signal = listOf(event("LATE_REPAYMENT", -50, "Late repayment", "Penalty")).toSignals().single()
        assertEquals(SignalKind.PENALTY, signal.kind, "it contains 'repayment' but is a penalty")
    }

    @Test
    fun a_type_that_nets_to_zero_is_dropped() {
        val signals = listOf(event("X", 20), event("X", -20)).toSignals()
        assertTrue(signals.isEmpty())
    }

    @Test
    fun portfolio_credit_uses_decimal_units_not_raw() {
        val credit = PortfolioDto(
            creditLimit = "100000.00", creditUsed = "57110.00", creditAvailable = "42890.00",
            interestRateBps = 700, tier = TierDto.Diamond,
        ).toCreditLine(null)

        assertEquals(Usdc.ofUnits("100000"), credit.limit)
        assertEquals(Usdc.ofUnits("57110"), credit.used)
        assertEquals(Tier.DIAMOND, credit.tier)
        assertEquals(0.5711f, credit.usedFraction)
    }

    @Test
    fun portfolio_lp_figures_are_decimal_units() {
        val lp = PortfolioDto(
            lpDeposited = "309992.00", lpCurrentValue = "309992.00",
            lpShares = "304160.03885247", lpApyBps = 160, lpPoolShareBps = 250,
            lpInterestEarned = "365.00",
        ).toLpPosition()

        assertEquals(Usdc.ofUnits("309992"), lp.value)
        assertEquals("304160", lp.shares, "shares are shown whole")
        assertEquals(2.5, lp.poolSharePercent)
        assertEquals(Usdc.ofUnits("1"), lp.dailyYield, "365 earned over a year is 1 a day")
    }
}
