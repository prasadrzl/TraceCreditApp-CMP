@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Usdc
import credit.trace.domain.model.*
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

// Label formatting shared by the mappers. The domain carries labels, so this is where they are made.

internal fun String.withHash() = if (startsWith("#")) this else "#$this"

/** "5d left", "Closed", "3d overdue" — never negative days. */

/** "2026-09-09" to "Sep 9". */
internal fun String.asShortDate(): String {
    val parts = split("-")
    if (parts.size != 3) return this
    val month = parts[1].toIntOrNull()?.minus(1)?.takeIf { it in MONTHS.indices } ?: return this
    return "${MONTHS[month]} ${parts[2].trimStart('0')}"
}

internal fun Usdc.toUnitsFloat(): Float = (raw.doubleValue(false) / 1_000_000.0).toFloat()

internal val MONTHS = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

internal fun Instant.asDate(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    return "${MONTHS[local.month.ordinal]} ${local.day}, ${local.year}"
}

internal fun String.parseIso(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

internal fun agoLabel(elapsed: kotlin.time.Duration): String {
    val seconds = elapsed.inWholeSeconds
    return when {
        seconds < 45 -> "just now"
        seconds < 3_600 -> "${elapsed.inWholeMinutes}m ago"
        seconds < 86_400 -> "${elapsed.inWholeHours}h ago"
        else -> "${elapsed.inWholeDays}d ago"
    }
}

internal fun percent(bps: Int): String = "${bps / 100}.${(bps % 100) / 10}%"

/** "$12.42M", for activity titles. */

/** "$12.42M", for activity titles. */
internal fun Usdc.compactLabel(): String {
    val units = raw.doubleValue(false) / 1_000_000.0
    return when {
        units >= 1_000_000 -> "$" + ((units / 1_000_000 * 100).toLong() / 100.0) + "M"
        units >= 1_000 -> "$" + units.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
        else -> "$" + ((units * 100).toLong() / 100.0)
    }
}
