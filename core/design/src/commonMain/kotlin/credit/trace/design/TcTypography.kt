package credit.trace.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Geist for UI text, Geist Mono for every figure, address and hash.
 *
 * The scale is the web app's, with the two smallest steps bumped — web's 10px and 11px sit below
 * comfortable legibility on a touch device held at arm's length, so they become 11sp and 12sp.
 *
 * Font files are not yet bundled; [uiFamily] and [monoFamily] fall back to the platform default
 * and sans/monospace until `Geist-*.ttf` and `GeistMono-*.ttf` (SIL OFL) are dropped into
 * `core/design/src/commonMain/composeResources/font/` and wired through generated `Res.font`.
 * Everything below is already correct — only the family assignment changes.
 */
@Immutable
data class TcTypography(
    val uiFamily: FontFamily = FontFamily.Default,
    val monoFamily: FontFamily = FontFamily.Monospace,
) {
    // ── UI text ───────────────────────────────────────────────────────────────
    val screenTitle =
        TextStyle(
            fontFamily = uiFamily,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
        )
    val sectionTitle =
        TextStyle(fontFamily = uiFamily, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val emphasis =
        TextStyle(fontFamily = uiFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val body = TextStyle(fontFamily = uiFamily, fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal)
    val caption = TextStyle(fontFamily = uiFamily, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal)
    val micro = TextStyle(fontFamily = uiFamily, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Normal)

    val button =
        TextStyle(fontFamily = uiFamily, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val chip = TextStyle(fontFamily = uiFamily, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)

    // ── Numeric — always Geist Mono, always tabular ───────────────────────────
    val heroPrimary = numeric(34.sp, 36.sp, FontWeight.SemiBold, (-0.6).sp)
    val hero = numeric(28.sp, 31.sp, FontWeight.SemiBold, (-0.4).sp)
    val gaugeValue = numeric(44.sp, 46.sp, FontWeight.SemiBold, (-0.8).sp)
    val statValue = numeric(20.sp, 24.sp, FontWeight.SemiBold, (-0.2).sp)
    val tileValue = numeric(16.sp, 21.sp, FontWeight.SemiBold)
    val numericEmphasis = numeric(14.sp, 19.sp, FontWeight.SemiBold)
    val numericBody = numeric(13.sp, 18.sp, FontWeight.Medium)
    val numericCaption = numeric(12.sp, 16.sp, FontWeight.Medium)
    val numericMicro = numeric(11.sp, 15.sp, FontWeight.Normal)

    /** Uppercase mono label with tracking — the `TOTAL VALUE LOCKED` style. */
    val microLabel = TextStyle(
        fontFamily = monoFamily,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.9.sp,
    )

    private fun numeric(
        size: androidx.compose.ui.unit.TextUnit,
        lineHeight: androidx.compose.ui.unit.TextUnit,
        weight: FontWeight,
        tracking: androidx.compose.ui.unit.TextUnit = 0.sp,
    ) = TextStyle(
        fontFamily = monoFamily,
        fontSize = size,
        lineHeight = lineHeight,
        fontWeight = weight,
        letterSpacing = tracking,
    )
}

val LocalTcTypography = staticCompositionLocalOf { TcTypography() }
