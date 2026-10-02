package credit.trace.domain.model

/**
 * The reputation ladder: what a score unlocks.
 */
/**
 * Reputation tier.
 *
 * Lives in domain, not in the design system: the tier ladder is a protocol rule — it decides
 * credit limits and interest rates — and only *happens* to have colours. The design module maps
 * a tier to colours; it does not own what a tier is.
 */
enum class Tier(val protocolName: String, val range: IntRange) {
    BRONZE("Bronze", 0..200),
    SILVER("Silver", 201..400),
    GOLD("Gold", 401..600),
    PLATINUM("Platinum", 601..800),
    DIAMOND("Diamond", 801..1000),
    ;

    /**
     * [protocolName] is the wire format, not display copy.
     *
     * The API groups by these names and `/pool/config` keys its tier table by them, so they are
     * part of the contract and must not be translated. Screens show them as proper nouns, the way
     * a token symbol is shown — that is a deliberate choice, not an un-extracted string.
     */

    val next: Tier? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun of(score: Int): Tier = entries.last { score >= it.range.first }
    }
}
