package credit.trace.feature

import credit.trace.chain.Usdc
import credit.trace.domain.model.LiquidationStats
import credit.trace.domain.model.RecoveryDestination
import credit.trace.domain.model.RecoveryShare
import credit.trace.domain.model.Tier
import credit.trace.domain.model.TierTerms
import credit.trace.domain.sample.SampleData
import credit.trace.feature.liquidations.LiquidationsUiState
import credit.trace.feature.markets.MarketsUiState
import credit.trace.feature.portfolio.PortfolioUiState
import credit.trace.feature.scorelog.ScoreFilter
import credit.trace.feature.scorelog.ScoreLogUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The figures screens quote about themselves.
 *
 * Each of these replaced a hardcoded fixture, so the thing worth pinning down is that they read
 * the data they claim to — and that they say nothing rather than something false when they can't.
 */
class DerivedStateTest {

    // ── Portfolio chart readout ───────────────────────────────────────────────

    private fun portfolio(series: Triple<List<Float>, List<Float>, List<Float>>) = PortfolioUiState(
        net = SampleData.netPosition,
        position = SampleData.lpPosition,
        reputation = SampleData.reputation,
        credit = SampleData.creditLine,
        loans = SampleData.allLoans,
        activity = SampleData.portfolioActivity,
        series = series,
    )

    @Test
    fun the_chart_readout_describes_the_newest_point() {
        val state = portfolio(Triple(listOf(1f, 2f, 7120f), listOf(3f, 4f, 10401f), listOf(5f, 6f, 3281f)))
        val point = state.latestPoint

        assertEquals(7120f, point?.net)
        assertEquals(10401f, point?.lp)
        assertEquals(3281f, point?.debt)
    }

    @Test
    fun an_empty_series_yields_no_readout_rather_than_a_zero_one() {
        assertNull(portfolio(Triple(emptyList(), emptyList(), emptyList())).latestPoint)
        assertNull(portfolio(Triple(listOf(1f), emptyList(), listOf(1f))).latestPoint, "a partial series is no series")
    }

    // ── Liquidation reserve cover ─────────────────────────────────────────────

    private fun liquidations(writtenOff: String, reserve: String) = LiquidationsUiState(
        stats = LiquidationStats(
            total = 47,
            recovered = Usdc.ofUnits("1820000"),
            writtenOff = Usdc.ofUnits(writtenOff),
            last24h = 3,
            recoverySplit = listOf(RecoveryShare(RecoveryDestination.POOL, 100)),
        ),
        recent = SampleData.liquidations,
        atRisk = SampleData.atRisk,
        terms = SampleData.vaultTerms.copy(reserveFund = Usdc.ofUnits(reserve)),
    )

    @Test
    fun cover_is_the_reserve_measured_against_what_was_lost() {
        assertEquals(5.0, liquidations(writtenOff = "200000", reserve = "1000000").coverageRatio)
    }

    @Test
    fun nothing_written_off_means_no_ratio_rather_than_infinity() {
        assertNull(liquidations(writtenOff = "0", reserve = "1240000").coverageRatio)
    }

    @Test
    fun the_keeper_last_ran_when_it_last_liquidated_something() {
        val state = liquidations(writtenOff = "1", reserve = "1")
        assertEquals(SampleData.liquidations.maxOf { it.occurredAt }, state.lastKeeperRun)
    }

    // ── Markets rate range ────────────────────────────────────────────────────

    private fun markets(terms: List<TierTerms>) = MarketsUiState(
        stats = SampleData.poolStats,
        depth = SampleData.marketDepth,
        terms = SampleData.vaultTerms,
        volume = SampleData.volume,
        recentBorrows = SampleData.liveActivity,
        recentLiquidations = SampleData.liquidations,
        tierTerms = terms,
    )

    @Test
    fun the_curve_quotes_the_cheapest_and_dearest_tier() {
        val range = markets(SampleData.tierTerms).borrowRateRange
        assertEquals(700, range?.first)
        assertEquals(2400, range?.second)
    }

    @Test
    fun no_tier_config_means_no_quoted_range() {
        assertNull(markets(emptyList()).borrowRateRange)
    }

    // ── Score log ─────────────────────────────────────────────────────────────

    @Test
    fun the_trend_readout_describes_the_most_recent_event() {
        val state = ScoreLogUiState(
            reputation = SampleData.reputation,
            trend = SampleData.scoreHistory,
            events = SampleData.scoreEvents,
            filter = ScoreFilter.ALL,
        )
        assertEquals(SampleData.scoreEvents.maxBy { it.occurredAt }, state.latestEvent)
    }

    @Test
    fun an_empty_log_yields_no_readout() {
        val state = ScoreLogUiState(SampleData.reputation, emptyList(), emptyList(), ScoreFilter.ALL)
        assertNull(state.latestEvent)
    }

    @Test
    fun a_filter_narrows_the_visible_events_without_touching_the_log() {
        val state = ScoreLogUiState(
            reputation = SampleData.reputation,
            trend = emptyList(),
            events = SampleData.scoreEvents,
            filter = ScoreFilter.PENALTIES,
        )
        assertEquals(SampleData.scoreEvents.size, state.events.size)
        assertEquals(SampleData.scoreEvents.count { it.points < 0 }, state.visible.size)
    }

    // ── Tier naming is wire format ────────────────────────────────────────────

    @Test
    fun tier_protocol_names_match_what_the_api_groups_by() {
        assertEquals("Bronze", Tier.BRONZE.protocolName)
        assertEquals("Diamond", Tier.DIAMOND.protocolName)
        assertEquals(Tier.entries.size, Tier.entries.map { it.protocolName }.toSet().size)
    }
}
