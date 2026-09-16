package credit.trace.feature.scorelog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.design.*
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.glyph
import credit.trace.feature.signedPoints
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.toChartPoints
import credit.trace.feature.tone
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import org.koin.compose.viewmodel.koinViewModel

/**
 * Score history — every on-chain reputation signal.
 *
 * Deliberately reuses Reputation's trend chart and signal breakdown rather than reimplementing
 * them; the design set says "same components" and that is the boundary that made `:core:design`
 * worth being its own module.
 */
@Composable
fun ScoreHistoryScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    viewModel: ScoreHistoryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.refresh() }
        is UiState.Content<ScoreLogUiState> ->
            ScoreHistoryContent(s.data, viewModel::selectFilter, onBack, modifier)
    }
}

@Composable
fun ScoreHistoryContent(
    state: ScoreLogUiState,
    onFilter: (ScoreFilter) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // The trend range is presentation-only — nothing outside this screen reacts to it, so unlike
    // the filter (which selects data) it stays in the composition.
    var range by remember { mutableIntStateOf(1) }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(title = "Score history", subtitle = "Every on-chain reputation signal", onBack = onBack)
        TcFilterChipRow(
            ScoreFilter.entries.map { it.label },
            ScoreFilter.entries.indexOf(state.filter),
            { onFilter(ScoreFilter.entries[it]) },
            modifier = Modifier.padding(horizontal = Tc.dimens.gutter),
        )
        TcGap(12.dp)

        TcScreenBody {
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(state.reputation.score.toString(), style = Tc.type.heroPrimary, color = Tc.colors.ink)
                        TcTierChip(state.reputation.tier)
                    }
                    Text(
                        "30d change ${state.reputation.change30d.signedPoints()}",
                        style = Tc.type.numericCaption,
                        color = Tc.colors.success,
                    )
                }
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile("Peak", state.reputation.peakScore.toString(), Modifier.weight(1f))
                    Tile("Signals", state.reputation.signalCount.toString(), Modifier.weight(1f))
                    Tile("Events", state.events.size.toString(), Modifier.weight(1f))
                }
            }

            TcCard {
                TcCardHeader("Trend") {
                    TcSegmentedControl(
                        listOf("30D", "90D", "All"),
                        range,
                        { range = it },
                        modifier = Modifier.width(160.dp),
                        compact = true,
                    )
                }
                TcGap(12.dp)
                Box {
                    TcLineChart(
                        // 30D is the tail of the same series, so the two ranges cannot disagree.
                        (if (range == 0) state.trend.takeLast(30) else state.trend).toChartPoints(),
                        height = 158.dp,
                    )
                    TcScrubReadout(
                        caption = "May 9 · drag to scrub",
                        value = "554 · −50 pts",
                        modifier = Modifier.padding(start = 120.dp, top = 20.dp),
                    )
                }
                TcGap(8.dp)
                TcAxisLabels(listOf(if (range == 0) "D-29" else "D-89", "Today"))
            }

            TcCard {
                TcCardHeader("Signal breakdown", note = "log₂ gain curve")
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.reputation.signals.forEach { signal ->
                        TcSignalBar(
                            signal.label,
                            signal.points,
                            signal.magnitude,
                            icon = if (signal.points >= 0) "✓" else "!",
                        )
                    }
                }
                TcGap(12.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(12.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Net score", style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text("${state.reputation.netSignalPoints} pts", style = Tc.type.tileValue, color = Tc.colors.ink)
                }
                Text(
                    "Base ${state.reputation.baseScore} + current tier bonus = ${state.reputation.score} displayed",
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                )
            }

            TcCard {
                TcCardHeader("Events")
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    state.visible.forEach { e ->
                        TcIconRow(
                            title = e.title,
                            subtitle = "${e.detail} · → ${e.resultingScore}",
                            icon = e.kind.glyph(),
                            tone = e.kind.tone(),
                            trailingPrimary = e.points.signedPoints(),
                            trailingPrimaryTone = if (e.points >= 0) TcTone.SUCCESS else TcTone.DANGER,
                            trailingTertiary = e.occurredAt.ago(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(label: String, value: String, modifier: Modifier = Modifier) {
    TcInsetPanel(modifier) {
        Text(label.uppercase(), style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
        Text(value, style = Tc.type.tileValue, color = Tc.colors.ink)
    }
}
