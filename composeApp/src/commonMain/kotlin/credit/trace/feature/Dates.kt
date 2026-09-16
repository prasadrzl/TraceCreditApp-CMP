package credit.trace.feature

import credit.trace.domain.model.Loan
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Instant → display string. The domain carries points in time; only the screen decides whether
 * one reads as "2d ago", "Sep 9" or "5d left".
 */
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

fun now(): Instant = Clock.System.now()

/** "Sep 9" */
fun Instant.shortDate(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    return "${MONTHS[local.month.ordinal]} ${local.day}"
}

/** "Sep 9, 2026" */
fun Instant.longDate(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    return "${MONTHS[local.month.ordinal]} ${local.day}, ${local.year}"
}

/** "just now", "3m ago", "2h ago", "5d ago" */
fun Instant.ago(now: Instant = now()): String {
    val elapsed = now - this
    val seconds = elapsed.inWholeSeconds
    return when {
        seconds < 45 -> "just now"
        seconds < 3_600 -> "${elapsed.inWholeMinutes}m ago"
        seconds < 86_400 -> "${elapsed.inWholeHours}h ago"
        else -> "${elapsed.inWholeDays}d ago"
    }
}

/** "18h 22m", "3d 4h" — for a reset or unlock still ahead. */
fun Instant.untilLabel(now: Instant = now()): String = (this - now).hoursMinutes()

fun Duration.hoursMinutes(): String {
    if (this <= Duration.ZERO) return "0m"
    val days = inWholeDays
    val hours = inWholeHours % 24
    val minutes = inWholeMinutes % 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}

/** "5d left", "due today", "3d overdue" — never negative days. */
fun Duration.countdown(): String {
    val days = inWholeDays
    return when {
        days > 1 -> "${days}d left"
        days == 1L -> "1d left"
        days == 0L -> "due today"
        else -> "${abs(days)}d overdue"
    }
}

fun Loan.remainingLabel(now: Instant = now()): String = remaining(now)?.countdown() ?: "Closed"

/** "14.0% APR · due Sep 9" — the meta line under a loan id. */
fun Loan.openedLabel(): String = "${interestRateBps.bpsPercent()} APR · due ${deadline.shortDate()}"
