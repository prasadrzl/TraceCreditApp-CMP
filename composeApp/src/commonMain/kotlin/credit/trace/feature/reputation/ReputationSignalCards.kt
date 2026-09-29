package credit.trace.feature.reputation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.domain.model.ScoreEvent
import credit.trace.feature.ago
import credit.trace.feature.glyph
import credit.trace.feature.signedPoints
import credit.trace.feature.toChartPoints
import credit.trace.feature.tone
import credit.trace.nav.OverflowDestination
import credit.trace.nav.ScreenNav
import credit.trace.resources.*
import credit.trace.ui.TcScreenBody
import org.jetbrains.compose.resources.stringResource

/** The Signals tab: the 30-day trend, the signal breakdown, and the recent-event log. */
@Composable
internal fun SignalsSection(state: ReputationUiState, nav: ScreenNav) = TcScreenBody {
    TcCard {
        TcCardHeader(
            stringResource(Res.string.reputation_score_history),
            note = stringResource(Res.string.note_30_days),
        )
        TcGap(Tc.dimens.cardGap)
        TcLineChart(state.history.toChartPoints(), height = 150.dp)
        TcGap(8.dp)
        TcAxisLabels(listOf(stringResource(Res.string.axis_d29), stringResource(Res.string.axis_today)))
        TcGap(Tc.dimens.cardGap)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallTile(
                stringResource(Res.string.reputation_30d_change),
                state.reputation.change30d.signedPoints(),
                Modifier.weight(1f),
                Tc.colors.success,
            )
            SmallTile(
                stringResource(Res.string.reputation_peak_score),
                state.reputation.peakScore.toString(),
                Modifier.weight(1f),
            )
            SmallTile(
                stringResource(Res.string.reputation_tab_signals),
                state.reputation.signalCount.toString(),
                Modifier.weight(1f),
            )
        }
    }

    TcCard {
        TcCardHeader(
            stringResource(Res.string.reputation_signal_breakdown),
            note = stringResource(Res.string.reputation_gain_curve),
        )
        TcGap(Tc.dimens.sectionGap)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.reputation.signals.forEach { signal ->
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
                stringResource(Res.string.points_count, state.reputation.netSignalPoints),
                style = Tc.type.tileValue,
                color = Tc.colors.ink,
            )
        }
        Text(
            stringResource(Res.string.reputation_base_note, state.reputation.baseScore, state.reputation.score),
            style = Tc.type.numericMicro,
            color = Tc.colors.inkTertiary,
        )
    }

    TcCard {
        TcCardHeader(stringResource(Res.string.reputation_recent_events))
        TcGap(Tc.dimens.sectionGap)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            state.events.take(4).forEach { event -> ScoreEventRow(event) }
        }
        TcGap(Tc.dimens.cardGap)
        TcSectionLink(stringResource(Res.string.reputation_view_all_events)) {
            nav.toOverflow(OverflowDestination.SCORE_HISTORY)
        }
    }
}

@Composable
private fun SmallTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = Tc.colors.ink,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(Tc.dimens.radiusInset))
            .background(Tc.colors.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
        Text(value, style = Tc.type.tileValue, color = valueColor)
    }
}

// ── Attestations ──────────────────────────────────────────────────────────────

@Composable
private fun ScoreEventRow(event: ScoreEvent) {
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
