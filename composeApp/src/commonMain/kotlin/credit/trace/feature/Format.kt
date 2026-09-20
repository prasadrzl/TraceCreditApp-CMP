package credit.trace.feature

import androidx.compose.runtime.Composable
import credit.trace.chain.Usdc
import credit.trace.design.ChartPoint
import credit.trace.design.MarkerStyle
import credit.trace.domain.model.PointEmphasis
import credit.trace.domain.model.SeriesPoint
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * USDC → display string.
 *
 * Formatting belongs at the UI edge, not in the domain: `Usdc` stays an exact 6-decimal integer
 * everywhere else, and only the last step turns it into "$12.42M". `Intl` has no multiplatform
 * equivalent, so these are the hand-ported versions of `web/lib/utils/format.ts`.
 */
private const val UNITS = 1_000_000.0

fun Usdc.toDollars(): Double = raw.doubleValue(false) / UNITS

/** "$12.42M", "$2.4k", "$505.75" — the compact form used in stat tiles. */
fun Usdc.compact(): String {
    val v = toDollars()
    return when {
        v >= 1_000_000 -> "$" + trim(v / 1_000_000, 2) + "M"
        v >= 1_000 -> "$" + group(v.toLong())
        else -> "$" + trim(v, 2)
    }
}

/** "$2,423.04" — always two decimals, for figures the user acts on. */
fun Usdc.money(): String {
    val v = toDollars()
    val negative = v < 0
    val abs = if (negative) -v else v
    val whole = abs.toLong()
    val cents = ((abs - whole) * 100 + 0.5).toLong().coerceIn(0, 99)
    return (if (negative) "−$" else "$") + group(whole) + "." + cents.toString().padStart(2, '0')
}

/** "$2,400" — whole dollars, for principals that never carry cents. */
fun Usdc.whole(): String {
    val v = toDollars()
    val negative = v < 0
    val abs = if (negative) -v else v
    return (if (negative) "−$" else "$") + group(abs.toLong())
}

/** Basis points as a percentage: 1400 → "14.0%". */
fun Int.bpsPercent(decimals: Int = 1): String {
    val whole = this / 100
    return if (decimals == 0) "$whole%" else "$whole." + ((this % 100) / 10) + "%"
}

/** A plain percentage figure: 0.08 → "0.08%". The unit belongs to the number, not the sentence. */
fun Double.percent(decimals: Int = 2): String = trim(this, decimals) + "%"

fun Int.percent(): String = "$this%"

/** A plain decimal, trimmed — for ratios that carry their own unit in the sentence. */
fun Double.round(decimals: Int = 1): String = trim(this, decimals)

/** "$1.0417" — USDC per LP share, four decimals. */
fun Double.sharePrice(): String = "$" + trim(this, 4)

/** "+22", "−50" — a signed delta without a unit. */
fun Int.signed(): String = (if (this >= 0) "+" else "−") + kotlin.math.abs(this)

@Composable
fun Int.signedPoints(): String = stringResource(Res.string.points_signed, signed())

/** Same shape as [Usdc.money], for a figure still being typed rather than one held on-chain. */
fun money(value: Double): String {
    val negative = value < 0
    val abs = if (negative) -value else value
    val whole = abs.toLong()
    val cents = ((abs - whole) * 100 + 0.5).toLong().coerceIn(0, 99)
    return (if (negative) "\u2212$" else "$") + group(whole) + "." + cents.toString().padStart(2, '0')
}

private fun group(value: Long): String = value.toString().reversed().chunked(3).joinToString(",").reversed()

private fun trim(value: Double, decimals: Int): String {
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    val scaled = (value * factor + 0.5).toLong()
    val whole = scaled / factor
    val frac = scaled % factor
    return group(whole) + "." + frac.toString().padStart(decimals, '0')
}

/** Unformatted units ("2120.50") — what an editable amount field can round-trip. */
fun Usdc.toPlainUnits(): String {
    val v = toDollars()
    val whole = v.toLong()
    val cents = ((v - whole) * 100 + 0.5).toLong().coerceIn(0, 99)
    return if (cents == 0L) whole.toString() else "$whole." + cents.toString().padStart(2, '0')
}

/**
 * Domain series → chart points.
 *
 * [PointEmphasis] says *why* a point matters (an event happened, a penalty landed); [MarkerStyle]
 * says how it is drawn. Keeping the mapping here means the chart component stays a chart component
 * and the domain never learns what a hollow marker is.
 */
fun List<SeriesPoint>.toChartPoints(): List<ChartPoint> = map {
    ChartPoint(
        value = it.value,
        marker = when (it.emphasis) {
            PointEmphasis.NONE -> MarkerStyle.NONE
            PointEmphasis.EVENT -> MarkerStyle.HOLLOW
            PointEmphasis.PENALTY -> MarkerStyle.DANGER
            PointEmphasis.CURRENT -> MarkerStyle.CURRENT
        },
    )
}

/** Evenly spaced tick labels for a chart, taken from the data rather than hard-coded. */
fun List<String>.axisTicks(count: Int = 6): List<String> {
    if (size <= count) return this
    val step = (size - 1).toFloat() / (count - 1)
    return (0 until count).map { this[(it * step).toInt().coerceAtMost(size - 1)] }
}
