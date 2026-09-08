@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Usdc
import credit.trace.data.LoanDto
import credit.trace.data.LoanStateDto
import credit.trace.data.ScoreBucketDto
import credit.trace.data.ScoreHistoryItemDto
import credit.trace.data.TierDto
import credit.trace.domain.model.LoanState
import credit.trace.domain.model.PointEmphasis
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
        state: LoanStateDto = LoanStateDto.Active,
        deadline: Instant = now + 5.days,
        principal: String = "2400000000",
        interest: String = "23040000",
        repaid: String = "0",
    ) = LoanDto(
        loanId = "42",
        borrower = "0x3f2a000000000000000000000000000000004e5f",
        principal = principal,
        interestRateBps = "1400",
        startBlock = "19500000",
        deadline = deadline.epochSeconds,
        repaid = repaid,
        accruedInterest = interest,
        state = 0,
        stateLabel = state,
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
    fun written_off_maps_to_liquidated() {
        assertEquals(LoanState.LIQUIDATED, loan(state = LoanStateDto.WrittenOff).toDomain(now).state)
        assertEquals(LoanState.DEFAULTED, loan(state = LoanStateDto.Defaulted).toDomain(now).state)
        assertEquals(LoanState.GRACE, loan(state = LoanStateDto.GracePeriod).toDomain(now).state)
    }

    @Test
    fun remaining_label_counts_down_and_never_goes_negative() {
        assertEquals("5d left", loan(deadline = now + 5.days).toDomain(now).remainingLabel)
        assertEquals("1d left", loan(deadline = now + 1.days).toDomain(now).remainingLabel)
        assertEquals("due today", loan(deadline = now).toDomain(now).remainingLabel)
        // An overdue loan must read as overdue, not as "-3d left".
        assertEquals("3d overdue", loan(deadline = now - 3.days).toDomain(now).remainingLabel)
    }

    @Test
    fun a_settled_loan_has_no_countdown() {
        val repaid = loan(state = LoanStateDto.Repaid, deadline = now - 30.days).toDomain(now)
        assertEquals("Closed", repaid.remainingLabel)
    }

    @Test
    fun score_buckets_fold_into_tiers_and_every_tier_is_present() {
        val counts = listOf(
            ScoreBucketDto(bucket = 0, count = 10),
            ScoreBucketDto(bucket = 150, count = 5),    // still Bronze
            ScoreBucketDto(bucket = 450, count = 20),   // Gold
            ScoreBucketDto(bucket = 950, count = 2),    // Diamond
        ).toTierCounts()

        assertEquals(15, counts[Tier.BRONZE])
        assertEquals(20, counts[Tier.GOLD])
        assertEquals(2, counts[Tier.DIAMOND])
        assertEquals(0, counts[Tier.SILVER], "an empty tier still renders a row")
        assertEquals(5, counts.size)
    }

    private fun history(vararg scores: Pair<Int, Int>, source: String = "ON_TIME_REPAYMENT") =
        scores.mapIndexed { i, (previous, score) ->
            ScoreHistoryItemDto(
                wallet = "0x0", score = score, previousScore = previous,
                tier = TierDto.Gold, source = source,
                recordedAt = "2026-06-${(i + 1).toString().padStart(2, '0')}T00:00:00Z",
            )
        }

    @Test
    fun the_newest_history_point_is_the_current_one() {
        val series = history(500 to 520, 520 to 540, 540 to 590).toSeries()
        assertEquals(3, series.size)
        assertEquals(590f, series.last().value)
        assertEquals(PointEmphasis.CURRENT, series.last().emphasis)
    }

    @Test
    fun a_drop_in_score_is_marked_as_a_penalty() {
        val series = history(600 to 550, 550 to 560, 560 to 590).toSeries()
        assertEquals(PointEmphasis.PENALTY, series.first().emphasis)
        assertEquals(PointEmphasis.EVENT, series[1].emphasis)
    }

    @Test
    fun signals_group_by_source_and_sum_their_deltas() {
        val events = history(500 to 522, 522 to 544, source = "ON_TIME_REPAYMENT") +
            history(544 to 494, source = "LATE_REPAYMENT_PENALTY")

        val signals = events.toSignals()
        val repayment = signals.first { it.kind == SignalKind.REPAYMENT }
        val penalty = signals.first { it.kind == SignalKind.PENALTY }

        assertEquals(44, repayment.points, "two +22 repayments")
        assertEquals(-50, penalty.points)
        assertTrue(repayment.label.endsWith("(×2)"), "count shown when a source repeats")
        // Magnitude is relative to the largest absolute contribution, so the −50 penalty fills
        // the bar and the +44 of repayments is 44/50 — a penalty still reads at full weight.
        assertEquals(1f, penalty.magnitude)
        assertEquals(0.88f, repayment.magnitude)
    }

    @Test
    fun a_source_that_nets_to_zero_is_dropped() {
        val signals = (history(500 to 520) + history(520 to 500)).toSignals()
        assertTrue(signals.isEmpty(), "a signal worth no points is not a signal")
    }

    @Test
    fun source_names_are_humanised() {
        val signals = history(500 to 520, source = "DAO_GOVERNANCE_VOTE").toSignals()
        assertEquals("Dao governance vote", signals.single().label)
        assertEquals(SignalKind.GOVERNANCE, signals.single().kind)
    }
}
