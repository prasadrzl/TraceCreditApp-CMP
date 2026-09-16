@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Usdc
import credit.trace.data.AtRiskDto
import credit.trace.data.DecayEntryDto
import credit.trace.data.DepthPointDto
import credit.trace.data.LoanDto
import credit.trace.data.LoanSnapshotDto
import credit.trace.data.PortfolioDto
import credit.trace.data.ScoreBucketDto
import credit.trace.data.ScoreDistributionDto
import credit.trace.data.ScoreEventDto
import credit.trace.data.TierDto
import credit.trace.data.VaultTransactionDto
import credit.trace.data.YieldPointDto
import credit.trace.domain.model.LoanState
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
            tier = TierDto.Silver,
            score = 384,
            debt = "4388000000",
            ltv = 100,
            threshold = 100,
            health = 50,
        ).toDomain()

        assertEquals(0.5, position.healthFactor)
        assertTrue(position.critical, "a health factor below 1 is critical")
        assertEquals("100% / 100%", position.ltvLabel)
        assertEquals(Usdc.ofUnits("4388"), position.debt)
    }

    private fun event(type: String, delta: Int, sub: String = "", sourceType: String = "") = ScoreEventDto(
        wallet = "0x0",
        signalType = type,
        signalSub = sub,
        source = "Loan #1",
        sourceType = sourceType,
        delta = delta,
        scoreAfter = 500 + delta,
        occurredAt = "2026-06-01T00:00:00Z",
    )

    @Test
    fun score_events_adapt_to_signal_inputs() {
        val inputs = listOf(
            event("ON_TIME_REPAYMENT", 22, "On-time repayment"),
            event("LATE_REPAYMENT", -50, "Late repayment", "Penalty"),
        ).toSignalInputs()

        assertEquals(2, inputs.size)
        assertEquals("ON_TIME_REPAYMENT", inputs[0].type)
        assertEquals("On-time repayment", inputs[0].label)
        assertEquals(-50, inputs[1].delta)
        assertEquals("Penalty", inputs[1].sourceType)
    }

    @Test
    fun portfolio_credit_uses_decimal_units_not_raw() {
        val credit = PortfolioDto(
            creditLimit = "100000.00",
            creditUsed = "57110.00",
            creditAvailable = "42890.00",
            interestRateBps = 700,
            tier = TierDto.Diamond,
        ).toCreditLine(null)

        assertEquals(Usdc.ofUnits("100000"), credit.limit)
        assertEquals(Usdc.ofUnits("57110"), credit.used)
        assertEquals(Tier.DIAMOND, credit.tier)
        assertEquals(0.5711f, credit.usedFraction)
    }

    @Test
    fun portfolio_lp_figures_are_decimal_units() {
        val lp = PortfolioDto(
            lpDeposited = "309992.00",
            lpCurrentValue = "309992.00",
            lpShares = "304160.03885247",
            lpApyBps = 160,
            lpPoolShareBps = 250,
            lpInterestEarned = "365.00",
        ).toLpPosition()

        assertEquals(Usdc.ofUnits("309992"), lp.value)
        assertEquals("304160", lp.shares, "shares are shown whole")
        assertEquals(2.5, lp.poolSharePercent)
        assertEquals(Usdc.ofUnits("1"), lp.dailyYield, "365 earned over a year is 1 a day")
    }

    @Test
    fun depth_points_scale_to_millions_as_parallel_series() {
        val depth = listOf(
            DepthPointDto("2026-06-09T00:00:00Z", "50986730.00", "37608241.00", 7376),
            DepthPointDto("2026-06-10T00:00:00Z", "51000000.00", "38000000.00", 7450),
        ).toDepth(distribution = listOf(1f))

        assertEquals(2, depth.supplied.size)
        assertEquals(2, depth.borrowed.size)
        assertEquals(50.98673f, depth.supplied[0])
        assertEquals(38f, depth.borrowed[1])
        assertEquals(listOf(1f), depth.distribution)
    }

    @Test
    fun yield_series_normalises_apy_and_volume_independently() {
        val series = listOf(
            YieldPointDto("2026-06-11", lpApyBps = 500, borrowed = "1000"),
            YieldPointDto("2026-06-12", lpApyBps = 1000, borrowed = "4000"),
        ).toYieldSeries()

        assertEquals(0.5f, series[0].yieldShare)
        assertEquals(0.25f, series[0].borrowShare)
        assertEquals(1f, series[1].yieldShare, "each axis peaks at its own maximum")
        assertEquals(1f, series[1].borrowShare)
        assertEquals("Jun 12", series[1].dateLabel)
    }

    @Test
    fun a_decay_entry_that_is_expiring_carries_a_note_only_when_it_costs_points() {
        val positive = DecayEntryDto(
            signalType = "ON_TIME_REPAYMENT", signalSub = "On-time repayment", source = "Loan #12",
            delta = 22, startsAt = "2026-07-01T00:00:00Z", endsAt = "2026-09-29T00:00:00Z",
            decayDays = 90, elapsed = 0.85, daysLeft = 10, expiringSoon = true,
        ).toDomain()
        assertTrue(positive.atRisk)
        assertTrue(positive.note!!.contains("22 pts"))
        assertEquals("On-time repayment (Loan #12)", positive.signal)

        val penalty = DecayEntryDto(delta = -50, daysLeft = 10, expiringSoon = true).toDomain()
        assertTrue(penalty.atRisk)
        assertEquals(null, penalty.note, "a penalty lifting is not a loss to warn about")
    }

    @Test
    fun a_vault_transaction_is_a_deposit_unless_it_says_otherwise() {
        val deposit = VaultTransactionDto("deposit", "10000.00", occurredAt = "2026-04-16T09:49:44Z").toDomain()
        assertTrue(deposit.inbound)
        assertEquals("Deposit", deposit.kind)
        assertEquals(Usdc.ofUnits("10000"), deposit.amount)
        assertEquals("\u2014", deposit.txHash, "no hash recorded is shown as a dash, not empty")

        assertTrue(!VaultTransactionDto("withdraw", "1").toDomain().inbound)
    }

    @Test
    fun debt_series_counts_a_loan_from_open_until_settled() {
        val today = Instant.parse("2026-06-10T12:00:00Z")
        val series = listOf(
            // Opened day 2 of a 5-day window, still open.
            LoanSnapshotDto("1", principal = "1000000000", status = "active", createdAt = "2026-06-07T00:00:00Z"),
            // Opened before the window, repaid on day 3.
            LoanSnapshotDto(
                "2",
                principal = "500000000",
                status = "repaid",
                dueAt = Instant.parse("2026-06-08T23:00:00Z").epochSeconds.toString(),
                createdAt = "2026-06-01T00:00:00Z",
            ),
        ).toDebtSeries(days = 5, now = today)

        assertEquals(5, series.size)
        assertEquals(500f, series[0], "day 1: only the older loan")
        assertEquals(1500f, series[1], "day 2: both")
        assertEquals(1000f, series[3], "day 4: the repaid one has dropped off")
        assertEquals(1000f, series[4])
    }
}
