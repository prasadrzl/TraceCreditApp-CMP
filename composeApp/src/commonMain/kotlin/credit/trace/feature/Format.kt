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

/**
 * Number conventions, stated once.
 *
 * Deliberately *not* locale-derived. TraceCredit quotes one asset — USDC — and a stablecoin reads
 * as "$12,420.00" to every audience the way a ticker symbol does; switching the separator by
 * device locale would make the same balance look like a different number depending on the phone.
 * They live here as constants so the decision is one edit away if that judgement ever changes.
 */
private const val CURRENCY = "$"
private const val MINUS = "\u2212"
private const val GROUP = ","
private const val DECIMAL = "."

fun Usdc.toDollars(): Double = raw.doubleValue(false) / UNITS

/** "$12.42M", "$2.4k", "$505.75" — the compact form used in stat tiles. */
fun Usdc.compact(): String {
    val v = toDollars()
    val negative = v < 0
    val abs = if (negative) -v else v
    val body = when {
        abs >= 1_000_000 -> CURRENCY + trim(abs / 1_000_000, 2) + "M"
        abs >= 1_000 -> CURRENCY + group(abs.toLong())
        else -> CURRENCY + trim(abs, 2)
    }
    return if (negative) MINUS + body else body
}

/** "$2,423.04" — always two decimals, for figures the user acts on. */
fun Usdc.money(): String {
    val v = toDollars()
    val negative = v < 0
    val abs = if (negative) -v else v
    val whole = abs.toLong()
    val cents = ((abs - whole) * 100 + 0.5).toLong().coerceIn(0, 99)
    return sign(negative) + group(whole) + DECIMAL + cents.toString().padStart(2, '0')
}

/** "$2,400" — whole dollars, for principals that never carry cents. */
fun Usdc.whole(): String {
    val v = toDollars()
    val negative = v < 0
    val abs = if (negative) -v else v
    return sign(negative) + group(abs.toLong())
}

/**
 * Basis points as a percentage: 1400 → "14.0%", and 476 at two decimals → "4.76%".
 *
 * Basis points *are* hundredths of a percent, so two decimals is exact and anything shorter is a
 * rounding choice — which is why this divides rather than slicing digits off the remainder.
 */
fun Int.bpsPercent(decimals: Int = 1): String =
    if (decimals == 0) "${this / 100}%" else trim(this / 100.0, decimals) + "%"

/** A plain percentage figure: 0.08 → "0.08%". The unit belongs to the number, not the sentence. */
fun Double.percent(decimals: Int = 2): String = trim(this, decimals) + "%"

fun Int.percent(): String = "$this%"

/** A plain decimal, trimmed — for ratios that carry their own unit in the sentence. */
fun Double.round(decimals: Int = 1): String = trim(this, decimals)

/** "$1.0417" — USDC per LP share, four decimals. */
fun Double.sharePrice(): String = CURRENCY + trim(this, 4)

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
    return sign(negative) + group(whole) + DECIMAL + cents.toString().padStart(2, '0')
}

private fun sign(negative: Boolean) = (if (negative) MINUS else "") + CURRENCY

private fun group(value: Long): String = value.toString().reversed().chunked(3).joinToString(GROUP).reversed()

private fun trim(value: Double, decimals: Int): String {
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    // Rounded on the magnitude, then signed back: rounding a negative directly leaves the whole
    // and fractional parts both negative, which prints as "-5.-49".
    val negative = value < 0
    val magnitude = if (negative) -value else value
    val scaled = (magnitude * factor + 0.5).toLong()
    val body = group(scaled / factor) + DECIMAL + (scaled % factor).toString().padStart(decimals, '0')
    return if (negative) MINUS + body else body
}

/** Unformatted units ("2120.50") — what an editable amount field can round-trip. */
fun Usdc.toPlainUnits(): String {
    val v = toDollars()
    val whole = v.toLong()
    val cents = ((v - whole) * 100 + 0.5).toLong().coerceIn(0, 99)
    return if (cents == 0L) whole.toString() else whole.toString() + DECIMAL + cents.toString().padStart(2, '0')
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
