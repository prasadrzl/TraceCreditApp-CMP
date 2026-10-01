package credit.trace.feature.reputation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.feature.ScoreEventRow
import credit.trace.feature.SignalBreakdownCard
import credit.trace.feature.signedPoints
import credit.trace.feature.toChartPoints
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
            TcMiniTile(
                stringResource(Res.string.reputation_30d_change),
                state.reputation.change30d.signedPoints(),
                Modifier.weight(1f),
                valueColor = Tc.colors.success,
            )
            TcMiniTile(
                stringResource(Res.string.reputation_peak_score),
                state.reputation.peakScore.toString(),
                Modifier.weight(1f),
            )
            TcMiniTile(
                stringResource(Res.string.reputation_tab_signals),
                state.reputation.signalCount.toString(),
                Modifier.weight(1f),
            )
        }
    }

    SignalBreakdownCard(state.reputation)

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

// ── Attestations ──────────────────────────────────────────────────────────────
