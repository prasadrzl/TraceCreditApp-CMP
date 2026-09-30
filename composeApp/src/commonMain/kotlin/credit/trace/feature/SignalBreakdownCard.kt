package credit.trace.feature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import credit.trace.design.Tc
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcGap
import credit.trace.design.TcSignalBar
import credit.trace.domain.model.Reputation
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * What each signal contributes to a score, and what they sum to.
 *
 * Shared by the Reputation tab and the Score-history screen. Both already claimed to reuse it —
 * the Reputation docstring said so in as many words — but each carried its own copy, so a change
 * to the breakdown had to be made twice or the two screens quietly disagreed.
 */
@Composable
fun SignalBreakdownCard(reputation: Reputation) {
    TcCard {
        TcCardHeader(
            stringResource(Res.string.reputation_signal_breakdown),
            note = stringResource(Res.string.reputation_gain_curve),
        )
        TcGap(Tc.dimens.sectionGap)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            reputation.signals.forEach { signal ->
                TcSignalBar(
                    label = signal.label,
                    points = signal.points,
                    magnitude = signal.magnitude,
                    icon = if (signal.points >= 0) "✓" else "!",
                )
            }
        }
        TcGap(Tc.dimens.cardGap)
        Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
        TcGap(Tc.dimens.cardGap)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(Res.string.reputation_net_score), style = Tc.type.emphasis, color = Tc.colors.ink)
            Text(
                stringResource(Res.string.points_count, reputation.netSignalPoints),
                style = Tc.type.tileValue,
                color = Tc.colors.ink,
            )
        }
        Text(
            stringResource(Res.string.reputation_base_note, reputation.baseScore, reputation.score),
            style = Tc.type.numericMicro,
            color = Tc.colors.inkTertiary,
        )
    }
}
