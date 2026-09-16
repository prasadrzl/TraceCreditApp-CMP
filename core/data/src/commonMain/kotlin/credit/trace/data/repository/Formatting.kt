package credit.trace.data.repository

import credit.trace.chain.Usdc
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant

// Parsing shared by the mappers. Labels are the UI's job; the domain carries values.

internal fun String.withHash() = if (startsWith("#")) this else "#$this"

internal fun Usdc.toUnitsFloat(): Float = (raw.doubleValue(false) / 1_000_000.0).toFloat()

internal fun String.parseIso(): Instant? = runCatching { Instant.parse(this) }.getOrNull()

/** "2026-09-09", or a longer ISO string whose date prefix is what matters. */
internal fun String.parseDay(): Instant? =
    runCatching { LocalDate.parse(take(10)).atStartOfDayIn(TimeZone.UTC) }.getOrNull()

internal fun Long.epochSecondsOrNull(): Instant? = takeIf { it > 0 }?.let { Instant.fromEpochSeconds(it) }
