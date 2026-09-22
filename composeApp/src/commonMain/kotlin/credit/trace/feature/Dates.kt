package credit.trace.feature

import androidx.compose.runtime.Composable
import credit.trace.domain.model.Loan
import credit.trace.resources.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Instant → display string. The domain carries points in time; only the screen decides whether
 * one reads as "2d ago", "Sep 9" or "5d left".
 */
private val MONTHS = listOf(
    Res.string.month_jan, Res.string.month_feb, Res.string.month_mar, Res.string.month_apr,
    Res.string.month_may, Res.string.month_jun, Res.string.month_jul, Res.string.month_aug,
    Res.string.month_sep, Res.string.month_oct, Res.string.month_nov, Res.string.month_dec,
)

fun now(): Instant = Clock.System.now()

/** "Sep 9" — the template carries the order, so a locale can put the day first. */
@Composable
fun Instant.shortDate(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    return stringResource(Res.string.date_short, stringResource(MONTHS[local.month.ordinal]), local.day)
}

/** "Sep 9, 2026" */
@Composable
fun Instant.longDate(): String {
    val local = toLocalDateTime(TimeZone.currentSystemDefault())
    return stringResource(Res.string.date_long, stringResource(MONTHS[local.month.ordinal]), local.day, local.year)
}

/** "just now", "3m ago", "2h ago", "5d ago" */
@Composable
fun Instant.ago(now: Instant = now()): String {
    val elapsed = now - this
    val seconds = elapsed.inWholeSeconds
    return when {
        seconds < 45 -> stringResource(Res.string.time_just_now)
        seconds < 3_600 -> stringResource(Res.string.time_minutes_ago, elapsed.inWholeMinutes)
        seconds < 86_400 -> stringResource(Res.string.time_hours_ago, elapsed.inWholeHours)
        else -> stringResource(Res.string.time_days_ago, elapsed.inWholeDays)
    }
}

/** "18h 22m", "3d 4h" — for a reset or unlock still ahead. */
@Composable
fun Instant.untilLabel(now: Instant = now()): String = (this - now).hoursMinutes()

@Composable
fun Duration.hoursMinutes(): String {
    if (this <= Duration.ZERO) return stringResource(Res.string.time_zero_minutes)
    val days = inWholeDays
    val hours = inWholeHours % 24
    val minutes = inWholeMinutes % 60
    return when {
        days > 0 -> stringResource(Res.string.time_days_hours, days, hours)
        hours > 0 -> stringResource(Res.string.time_hours_minutes, hours, minutes)
        else -> stringResource(Res.string.time_minutes, minutes)
    }
}

/** "5d left", "due today", "3d overdue" — never negative days. */
@Composable
fun Duration.countdown(): String {
    val days = inWholeDays
    return when {
        days > 0 -> stringResource(Res.string.loan_days_left, days)
        days == 0L -> stringResource(Res.string.loan_due_today)
        else -> stringResource(Res.string.loan_days_overdue, abs(days))
    }
}

@Composable
fun Loan.remainingLabel(now: Instant = now()): String =
    remaining(now)?.countdown() ?: stringResource(Res.string.loan_closed)

/** "14.0% APR · due Sep 9" — the meta line under a loan id. */
@Composable
fun Loan.openedLabel(): String =
    stringResource(Res.string.loan_meta, interestRateBps.bpsPercent(), deadline.shortDate())
