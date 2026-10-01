package credit.trace.feature

import androidx.compose.runtime.Composable
import credit.trace.design.TcIconRow
import credit.trace.design.TcTone
import credit.trace.domain.model.ScoreEvent
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * One scored on-chain event, as a row.
 *
 * The Reputation tab and the Score-history screen both list these, and each had built its own —
 * identical but for where the resulting score landed: Reputation gave it the trailing slot,
 * Score history folded it into the subtitle. Two spellings of one row is how the same event ends
 * up looking like two different things depending on which screen you reached it from.
 *
 * The trailing slot wins: it keeps the subtitle for the event's own detail, and it lines the
 * scores up down the column where they can be compared.
 */
@Composable
fun ScoreEventRow(event: ScoreEvent) {
    TcIconRow(
        title = event.title,
        subtitle = event.detail,
        icon = event.kind.glyph(),
        tone = event.kind.tone(),
        trailingPrimary = event.points.signedPoints(),
        trailingPrimaryTone = if (event.points >= 0) TcTone.SUCCESS else TcTone.DANGER,
        trailingSecondary = stringResource(Res.string.reputation_resulting_score, event.resultingScore),
        trailingTertiary = event.occurredAt.ago(),
    )
}
