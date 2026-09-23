package credit.trace.feature

import credit.trace.resources.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The thresholds, not the wording.
 *
 * Each of these is a boundary a reader would notice getting wrong — "1h ago" for something 59
 * minutes old, or "0d left" for a loan due tomorrow — and none of them is visible in a screenshot.
 */
class DatesTest {

    @Test
    fun anything_under_forty_five_seconds_is_just_now() {
        assertEquals(Res.string.time_just_now, 0.seconds.agoPhrase().resource)
        assertEquals(Res.string.time_just_now, 44.seconds.agoPhrase().resource)
        assertEquals(Res.string.time_minutes_ago, 45.seconds.agoPhrase().resource)
    }

    @Test
    fun minutes_give_way_to_hours_at_the_hour() {
        assertEquals(Res.string.time_minutes_ago, 59.minutes.agoPhrase().resource)
        assertEquals(Res.string.time_hours_ago, 60.minutes.agoPhrase().resource)
    }

    @Test
    fun hours_give_way_to_days_at_the_day() {
        assertEquals(Res.string.time_hours_ago, 23.hours.agoPhrase().resource)
        assertEquals(Res.string.time_days_ago, 24.hours.agoPhrase().resource)
    }

    @Test
    fun the_quoted_figure_is_in_the_unit_the_phrase_names() {
        assertEquals(listOf(5L), 5.minutes.agoPhrase().args)
        assertEquals(listOf(3L), 3.hours.agoPhrase().args)
        assertEquals(listOf(9L), 9.days.agoPhrase().args)
    }

    @Test
    fun a_countdown_never_reports_negative_days() {
        assertEquals(Res.string.loan_days_left, 5.days.countdownPhrase().resource)
        assertEquals(listOf(5L), 5.days.countdownPhrase().args)
        assertEquals(Res.string.loan_due_today, 3.hours.countdownPhrase().resource)
        assertEquals(Res.string.loan_days_overdue, (-3).days.countdownPhrase().resource)
        assertEquals(listOf(3L), (-3).days.countdownPhrase().args, "overdue days are quoted unsigned")
    }

    @Test
    fun a_deadline_less_than_a_day_out_is_due_today_not_a_day_left() {
        assertEquals(Res.string.loan_due_today, 23.hours.countdownPhrase().resource)
        assertEquals(Res.string.loan_days_left, 24.hours.countdownPhrase().resource)
    }

    @Test
    fun a_window_ahead_reads_in_its_largest_two_units() {
        assertEquals(Res.string.time_days_hours, (3.days + 4.hours).hoursMinutesPhrase().resource)
        assertEquals(listOf(3L, 4L), (3.days + 4.hours).hoursMinutesPhrase().args)
        assertEquals(Res.string.time_hours_minutes, (18.hours + 22.minutes).hoursMinutesPhrase().resource)
        assertEquals(listOf(18L, 22L), (18.hours + 22.minutes).hoursMinutesPhrase().args)
        assertEquals(Res.string.time_minutes, 22.minutes.hoursMinutesPhrase().resource)
    }

    @Test
    fun a_window_already_past_reports_nothing_left_rather_than_a_negative() {
        assertEquals(Res.string.time_zero_minutes, (-5).hours.hoursMinutesPhrase().resource)
        assertEquals(Res.string.time_zero_minutes, 0.minutes.hoursMinutesPhrase().resource)
    }
}
