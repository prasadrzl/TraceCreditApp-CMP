package credit.trace.feature

import androidx.compose.runtime.Composable
import credit.trace.domain.model.Loan
import credit.trace.resources.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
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

/**
 * Which unit an elapsed duration reads in, and the figure to quote.
 *
 * Split from the rendering so the thresholds can be tested without a composition — the bug this
 * shape prevents is an off-by-one at a boundary, which no screenshot would catch.
 */
internal fun Duration.agoPhrase(): Phrase = when {
    inWholeSeconds < 45 -> Phrase(Res.string.time_just_now)
    inWholeSeconds < 3_600 -> Phrase(Res.string.time_minutes_ago, inWholeMinutes)
    inWholeSeconds < 86_400 -> Phrase(Res.string.time_hours_ago, inWholeHours)
    else -> Phrase(Res.string.time_days_ago, inWholeDays)
}

/** A resource plus the numbers it interpolates. */
internal data class Phrase(val resource: StringResource, val args: List<Long> = emptyList()) {
    constructor(resource: StringResource, vararg args: Long) : this(resource, args.toList())
}

@Composable
internal fun Phrase.resolve(): String =
    if (args.isEmpty()) stringResource(resource) else stringResource(resource, *args.toTypedArray())

/** "just now", "3m ago", "2h ago", "5d ago" */
@Composable
fun Instant.ago(now: Instant = now()): String = (now - this).agoPhrase().resolve()

/** "18h 22m", "3d 4h" — for a reset or unlock still ahead. */
@Composable
fun Instant.untilLabel(now: Instant = now()): String = (this - now).hoursMinutes()

internal fun Duration.hoursMinutesPhrase(): Phrase {
    if (this <= Duration.ZERO) return Phrase(Res.string.time_zero_minutes)
    val days = inWholeDays
    val hours = inWholeHours % 24
    val minutes = inWholeMinutes % 60
    return when {
        days > 0 -> Phrase(Res.string.time_days_hours, days, hours)
        hours > 0 -> Phrase(Res.string.time_hours_minutes, hours, minutes)
        else -> Phrase(Res.string.time_minutes, minutes)
    }
}

@Composable
fun Duration.hoursMinutes(): String = hoursMinutesPhrase().resolve()

internal fun Duration.countdownPhrase(): Phrase = when {
    inWholeDays > 0 -> Phrase(Res.string.loan_days_left, inWholeDays)
    inWholeDays == 0L -> Phrase(Res.string.loan_due_today)
    else -> Phrase(Res.string.loan_days_overdue, abs(inWholeDays))
}

/** "5d left", "due today", "3d overdue" — never negative days. */
@Composable
fun Duration.countdown(): String = countdownPhrase().resolve()

@Composable
fun Loan.remainingLabel(now: Instant = now()): String =
    remaining(now)?.countdown() ?: stringResource(Res.string.loan_closed)

/** "14.0% APR · due Sep 9" — the meta line under a loan id. */
@Composable
fun Loan.openedLabel(): String =
    stringResource(Res.string.loan_meta, interestRateBps.bpsPercent(), deadline.shortDate())
