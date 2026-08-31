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
import credit.trace.design.*
import credit.trace.feature.borrow.points
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody

/**
 * Score history — every on-chain reputation signal.
 *
 * Deliberately reuses Reputation's trend chart and signal breakdown rather than reimplementing
 * them; the design set says "same components" and that is the boundary that made `:core:design`
 * worth being its own module.
 */
@Composable
fun ScoreHistoryScreen(modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    var range by remember { mutableIntStateOf(1) }
    var filter by remember { mutableIntStateOf(0) }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(title = "Score history", subtitle = "Every on-chain reputation signal", onBack = onBack)
        TcFilterChipRow(
            PreviewDetail.scoreFilters, filter, { filter = it },
            modifier = Modifier.padding(horizontal = Tc.dimens.gutter),
        )
        TcGap(12.dp)

        TcScreenBody {
            TcCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(PreviewData.User.SCORE.toString(), style = Tc.type.heroPrimary, color = Tc.colors.ink)
                        TcTierChip(PreviewData.User.TIER)
                    }
                    Text(
                        "30d change +${PreviewData.User.CHANGE_30D} pts",
                        style = Tc.type.numericCaption,
                        color = Tc.colors.success,
                    )
                }
                TcGap(13.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile("Peak", PreviewData.User.PEAK_SCORE.toString(), Modifier.weight(1f))
                    Tile("Signals", PreviewData.User.SIGNAL_COUNT.toString(), Modifier.weight(1f))
                    Tile("Events", "22", Modifier.weight(1f))
                }
            }

            TcCard {
                TcCardHeader("Trend") {
                    TcSegmentedControl(
                        listOf("30D", "90D", "All"), range, { range = it },
                        modifier = Modifier.width(160.dp), compact = true,
                    )
                }
                TcGap(12.dp)
                Box {
                    TcLineChart(
                        if (range == 0) PreviewScreens.scoreHistory else PreviewDetail.trend90d,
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
                    PreviewData.signalBreakdown.forEach { s ->
                        TcSignalBar(s.label, s.points, s.magnitudeBps / 10_000f, icon = if (s.points >= 0) "✓" else "!")
                    }
                }
                TcGap(12.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(12.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Net score", style = Tc.type.emphasis, color = Tc.colors.ink)
                    Text("${PreviewData.User.NET_SIGNAL_POINTS} pts", style = Tc.type.tileValue, color = Tc.colors.ink)
                }
                Text(
                    "Base ${PreviewData.User.BASE_SCORE} + current tier bonus = ${PreviewData.User.SCORE} displayed",
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                )
            }

            TcCard {
                TcCardHeader("Events")
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PreviewDetail.scoreLogEvents.forEach { e ->
                        TcIconRow(
                            title = e.title,
                            subtitle = "${e.sub} · → ${e.resulting}",
                            icon = e.icon,
                            tone = e.tone,
                            trailingPrimary = points(e.points),
                            trailingPrimaryTone = if (e.points >= 0) TcTone.SUCCESS else TcTone.DANGER,
                            trailingTertiary = e.ago,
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
