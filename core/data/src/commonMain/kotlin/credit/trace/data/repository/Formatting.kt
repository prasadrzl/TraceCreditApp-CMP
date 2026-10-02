package credit.trace.data.repository

import credit.trace.chain.Usdc
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant

// Parsing shared by the mappers. Labels are the UI's job; the domain carries values.

internal fun String.withHash() = if (startsWith("#")) this else "#$this"

internal fun Usdc.toUnitsFloat(): Float = (raw.doubleValue(false) / 1_000_000.0).toFloat()

/**
 * Numbers the API sends as strings.
 *
 * Amounts cross the wire quoted so a 6-decimal integer survives JSON without touching a Double,
 * and the same habit extends to volumes and rates. A missing or unparseable figure means "the API
 * did not report one", which for every call site here reads as zero rather than as a failure —
 * stated once so twelve mappers stop spelling `?: 0.0` for themselves.
 */
internal fun String.asDouble(): Double = toDoubleOrNull() ?: 0.0

internal fun String.asLong(): Long = toLongOrNull() ?: 0L

internal fun String.asInt(): Int = toIntOrNull() ?: 0

internal fun String.parseIso(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

/** "2026-09-09", or a longer ISO string whose date prefix is what matters. */
internal fun String.parseDay(): Instant? =
    runCatching { LocalDate.parse(take(10)).atStartOfDayIn(TimeZone.UTC) }.getOrNull()

internal fun Long.epochSecondsOrNull(): Instant? = takeIf { it > 0 }?.let { Instant.fromEpochSeconds(it) }
