package credit.trace.feature

import credit.trace.chain.Usdc
import kotlin.test.Test
import kotlin.test.assertEquals

/** The formatters are the last step before a number reaches a user, so the edges matter most. */
class FormatTest {

    @Test
    fun money_always_carries_two_decimals() {
        assertEquals("$2,423.04", Usdc.ofUnits("2423.04").money())
        assertEquals("$0.00", Usdc.ZERO.money())
        assertEquals("$1,000.00", Usdc.ofUnits("1000").money())
    }

    @Test
    fun a_negative_amount_leads_with_a_minus_then_the_symbol() {
        assertEquals("−$40.00", Usdc.ofUnits("-40").money())
        assertEquals("−$40", Usdc.ofUnits("-40").whole())
    }

    @Test
    fun whole_drops_the_cents_it_is_given() {
        assertEquals("$2,400", Usdc.ofUnits("2400.99").whole())
    }

    @Test
    fun compact_switches_unit_at_a_thousand_and_a_million() {
        assertEquals("$999.50", Usdc.ofUnits("999.50").compact())
        assertEquals("$1,000", Usdc.ofUnits("1000").compact())
        assertEquals("$12.42M", Usdc.ofUnits("12420000").compact())
    }

    @Test
    fun basis_points_read_as_a_percentage() {
        assertEquals("14.0%", 1400.bpsPercent())
        assertEquals("14%", 1400.bpsPercent(decimals = 0))
        assertEquals("7.5%", 750.bpsPercent())
        assertEquals("0.0%", 0.bpsPercent())
    }

    @Test
    fun basis_points_honour_the_decimals_asked_for() {
        assertEquals("4.76%", 476.bpsPercent(decimals = 2))
        assertEquals("14.05%", 1405.bpsPercent(decimals = 2))
        assertEquals("14.00%", 1400.bpsPercent(decimals = 2))
        assertEquals("0.08%", 8.bpsPercent(decimals = 2), "a share under a tenth keeps its leading zero")
    }

    @Test
    fun a_negative_amount_formats_as_a_number_not_as_wreckage() {
        assertEquals("\u2212$5.50", Usdc.ofUnits("-5.50").compact())
        assertEquals("\u22125.50", (-5.5).round(decimals = 2))
        assertEquals("\u22120.08%", (-0.08).percent())
    }

    @Test
    fun a_signed_delta_uses_a_true_minus_not_a_hyphen() {
        assertEquals("+22", 22.signed())
        assertEquals("−50", (-50).signed())
        assertEquals("+0", 0.signed())
    }

    @Test
    fun plain_units_round_trip_into_an_editable_field() {
        assertEquals("2120.50", Usdc.ofUnits("2120.50").toPlainUnits())
        assertEquals("2120", Usdc.ofUnits("2120").toPlainUnits())
    }

    @Test
    fun share_price_keeps_four_decimals() {
        assertEquals("$1.0417", 1.0417.sharePrice())
        assertEquals("$1.0000", 1.0.sharePrice())
    }

    @Test
    fun percent_and_round_carry_their_own_unit() {
        assertEquals("0.08%", 0.08.percent())
        assertEquals("82%", 82.percent())
        assertEquals("5.8", 5.8.round())
    }

    @Test
    fun axis_ticks_thin_a_series_without_losing_its_ends() {
        val labels = (1..30).map { "d$it" }
        val ticks = labels.axisTicks(count = 6)
        assertEquals(6, ticks.size)
        assertEquals("d1", ticks.first())
        assertEquals("d30", ticks.last())
    }

    @Test
    fun a_series_shorter_than_the_tick_count_is_returned_whole() {
        assertEquals(listOf("a", "b"), listOf("a", "b").axisTicks(count = 6))
    }
}
