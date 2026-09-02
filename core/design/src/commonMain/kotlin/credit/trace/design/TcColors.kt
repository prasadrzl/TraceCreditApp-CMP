package credit.trace.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Ported verbatim from `web/styles/globals.css`.
 *
 * TraceCredit is deliberately not Material: hairline borders, 12dp radii, a 13sp base size and a
 * five-value tier scale that has no Material slot. Reading colour from MaterialTheme means
 * fighting M3 defaults on every screen, so components read from [LocalTcColors] instead and M3
 * is kept for behaviour only (ripple, sheets, text-field plumbing).
 */
@Immutable
data class TcColors(
    // Ground
    val ground: Color,
    val card: Color,
    val surface: Color,

    // Lines
    val line: Color,
    val lineSoft: Color,

    // Ink
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,

    // Brand — borrowing
    val brand: Color,
    val brandPressed: Color,
    val brandSubtle: Color,

    // Semantic
    val success: Color,      // lending / money-in
    val successPressed: Color,
    val successSubtle: Color,
    val warning: Color,      // grace period / expiring
    val warningSubtle: Color,
    val danger: Color,       // defaulted / liquidated
    val dangerPressed: Color,
    val dangerSubtle: Color,

    // App bars — the top band is dark, the navigation band is a violet tint, so both need
    // their own on-colours rather than borrowing ink/inkTertiary from the page ground.
    val barBackground: Color,
    val onBar: Color,
    val onBarMuted: Color,
    val onBarIcon: Color,
    val barStatus: Color,
    val navBackground: Color,
    val navLine: Color,
    val navActive: Color,
    val navInactive: Color,
    val navHandle: Color,

    // Tiers
    val bronze: TierColors,
    val silver: TierColors,
    val gold: TierColors,
    val platinum: TierColors,
    val diamond: TierColors,

    val isLight: Boolean,
) {
    fun tier(tier: Tier): TierColors = when (tier) {
        Tier.BRONZE -> bronze
        Tier.SILVER -> silver
        Tier.GOLD -> gold
        Tier.PLATINUM -> platinum
        Tier.DIAMOND -> diamond
    }
}

/**
 * Three values per tier, not one.
 *
 * The design set uses a different hue for the dot than for the label so text stays legible on the
 * tint — Gold is an #EF9F27 dot with #BA7517 text, Silver is #B4B2A9 with #5F5E5A. Collapsing
 * these into a single colour produces unreadable Gold and Silver chips.
 */
@Immutable
data class TierColors(
    /** The 5–6dp dot, and chart fills. */
    val dot: Color,
    /** Label text sitting on [subtle]. */
    val onSubtle: Color,
    /** Chip / badge ground. */
    val subtle: Color,
)

enum class Tier(val label: String, val range: IntRange) {
    BRONZE("Bronze", 0..200),
    SILVER("Silver", 201..400),
    GOLD("Gold", 401..600),
    PLATINUM("Platinum", 601..800),
    DIAMOND("Diamond", 801..1000);

    val next: Tier? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun of(score: Int): Tier = entries.last { score >= it.range.first }

        /** Points still needed to reach the next tier; 0 at Diamond. */
        fun pointsToNext(score: Int): Int =
            of(score).next?.let { it.range.first - score }?.coerceAtLeast(0) ?: 0
    }
}

val TcLightColors = TcColors(
    ground = Color(0xFFF5F4F0),
    card = Color(0xFFFFFFFF),
    surface = Color(0xFFF1EFF9),

    line = Color(0x14000000),      // rgba(0,0,0,0.08)
    lineSoft = Color(0x0D000000),  // rgba(0,0,0,0.05)

    ink = Color(0xFF1A1917),
    inkSecondary = Color(0xFF5F5E5A),
    inkTertiary = Color(0xFF8C8B87),

    brand = Color(0xFF534AB7),
    brandPressed = Color(0xFF3C3489),
    brandSubtle = Color(0xFFEEEDFE),

    success = Color(0xFF1D9E75),
    successPressed = Color(0xFF0F6E56),
    successSubtle = Color(0xFFE1F5EE),
    warning = Color(0xFFBA7517),
    warningSubtle = Color(0xFFFEF3E2),
    danger = Color(0xFFE24B4A),
    dangerPressed = Color(0xFFA32D2D),
    dangerSubtle = Color(0xFFFCEBEB),

    barBackground = Color(0xFF3C3489),
    onBar = Color(0xFFFFFFFF),
    onBarMuted = Color(0x8CFFFFFF),        // 55% white
    onBarIcon = Color(0xBFFFFFFF),         // 75% white
    // Mint, not #1D9E75 — the success green is tuned for a light ground and goes muddy on violet.
    barStatus = Color(0xFF5FD9AE),
    navBackground = Color(0xFFEEEDFE),
    navLine = Color(0x2E534AB7),           // rgba(83,74,183,0.18)
    navActive = Color(0xFF534AB7),
    navInactive = Color(0xFF8C8B87),
    navHandle = Color(0x2E000000),

    bronze = TierColors(Color(0xFFD85A30), Color(0xFFD85A30), Color(0xFFFBEDE7)),
    silver = TierColors(Color(0xFFB4B2A9), Color(0xFF5F5E5A), Color(0xFFF1EFF9)),
    gold = TierColors(Color(0xFFEF9F27), Color(0xFFBA7517), Color(0xFFFEF3E2)),
    platinum = TierColors(Color(0xFF378ADD), Color(0xFF378ADD), Color(0xFFE9F1FB)),
    diamond = TierColors(Color(0xFF534AB7), Color(0xFF534AB7), Color(0xFFEEEDFE)),

    isLight = true,
)

/**
 * Derived from the web app's `.dark` block. No dark artboards exist yet — these values ship
 * behind the system setting and want a design review before launch. Defining them now is what
 * keeps that review a palette swap rather than a rewrite.
 */
val TcDarkColors = TcColors(
    ground = Color(0xFF111110),
    card = Color(0xFF1C1C1A),
    surface = Color(0xFF242422),

    line = Color(0x14FFFFFF),
    lineSoft = Color(0x0DFFFFFF),

    ink = Color(0xFFEEEDE9),
    inkSecondary = Color(0xFFC2C0B6),
    inkTertiary = Color(0xFF888780),

    brand = Color(0xFF8C84E8),
    brandPressed = Color(0xFF6F66CE),
    brandSubtle = Color(0x2E534AB7),

    success = Color(0xFF4CC79B),
    successPressed = Color(0xFF2E9E77),
    successSubtle = Color(0x261D9E75),
    warning = Color(0xFFD9993D),
    warningSubtle = Color(0x2EBA7517),
    danger = Color(0xFFF0706F),
    dangerPressed = Color(0xFFC94F4E),
    dangerSubtle = Color(0x26E24B4A),

    // The top band is already dark, so it carries over unchanged; the navigation band cannot —
    // #EEEDFE would glare against a #111110 page.
    barBackground = Color(0xFF3C3489),
    onBar = Color(0xFFFFFFFF),
    onBarMuted = Color(0x8CFFFFFF),
    onBarIcon = Color(0xBFFFFFFF),
    barStatus = Color(0xFF5FD9AE),
    navBackground = Color(0xFF232043),
    navLine = Color(0x388C84E8),
    navActive = Color(0xFF8C84E8),
    navInactive = Color(0xFF888780),
    navHandle = Color(0x38FFFFFF),

    bronze = TierColors(Color(0xFFE0714B), Color(0xFFE0714B), Color(0x26D85A30)),
    silver = TierColors(Color(0xFFB4B2A9), Color(0xFFC2C0B6), Color(0x1FFFFFFF)),
    gold = TierColors(Color(0xFFEF9F27), Color(0xFFE0A94A), Color(0x2EBA7517)),
    platinum = TierColors(Color(0xFF5BA3EA), Color(0xFF5BA3EA), Color(0x26378ADD)),
    diamond = TierColors(Color(0xFF8C84E8), Color(0xFF8C84E8), Color(0x2E534AB7)),

    isLight = false,
)

val LocalTcColors = staticCompositionLocalOf { TcLightColors }
