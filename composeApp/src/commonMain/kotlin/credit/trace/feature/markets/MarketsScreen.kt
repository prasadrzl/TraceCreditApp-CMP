package credit.trace.feature.markets

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcBarChip
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatStrip

/**
 * Markets — reached from the app-bar overflow.
 *
 * Four charts behind a segmented control rather than stacked, which keeps the screen roughly one
 * viewport deep. Every chart that carried a Recharts hover tooltip gets a pinned readout instead.
 */
@Composable
fun MarketsScreen(modifier: Modifier = Modifier, onBack: () -> Unit = {}) {
    var chart by remember { mutableIntStateOf(0) }

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = "Markets",
            onBack = onBack,
            actions = { TcBarChip("USDC · Base") },
        )
        TcStatStrip(PreviewDetail.marketStats)
        TcGap(12.dp)

        TcScreenBody {
            TcSegmentedControl(PreviewDetail.marketTabs, chart, { chart = it }, compact = true)

            when (chart) {
                0 -> TcCard {
                    TcCardHeader("Interest rate curve", note = "APR vs utilisation")
                    TcGap(12.dp)
                    Box {
                        TcRateCurve(kinkFraction = 0.70f, capFraction = 0.90f, currentFraction = 0.66f)
                        TcScrubReadout(
                            caption = "drag to explore the curve",
                            value = "66.0% util · 14.00% APR",
                            modifier = Modifier.padding(start = 40.dp, top = 40.dp),
                        )
                    }
                    TcGap(8.dp)
                    TcAxisLabels(listOf("0%", "50%", "100%"))
                    TcGap(10.dp)
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
                        Text("KINK 70%", style = Tc.type.microLabel, color = Tc.colors.warning)
                        Text("CAP 90%", style = Tc.type.microLabel, color = Tc.colors.danger)
                    }
                }

                1 -> TcCard {
                    TcCardHeader("Pool depth", note = "30 days")
                    TcGap(12.dp)
                    TcAreaStack(PreviewDetail.depthSupplied, PreviewDetail.depthBorrowed)
                    TcGap(8.dp)
                    TcAxisLabels(listOf("D-29", "Today"))
                    TcGap(12.dp)
                    TcLegend(
                        listOf(
                            "Supplied ${PreviewData.Protocol.TVL}" to Tc.colors.success,
                            "Borrowed ${PreviewData.Protocol.BORROWED}" to Tc.colors.brand,
                        ),
                    )
                }

                2 -> TcCard {
                    TcCardHeader("Borrow & repay volume", note = "30 days")
                    TcGap(14.dp)
                    TcGroupedBars(PreviewScreens.volume, height = 140.dp)
                    TcGap(8.dp)
                    TcAxisLabels(PreviewScreens.volumeAxis)
                    TcGap(12.dp)
                    TcLegend(listOf("Borrow" to Tc.colors.brand, "Repay" to Tc.colors.success))
                }

                else -> TcCard {
                    TcCardHeader("Score distribution", note = "50-pt buckets")
                    TcGap(12.dp)
                    Box {
                        TcHistogram(
                            buckets = PreviewDetail.distribution.mapIndexed { i, v ->
                                v to Tc.colors.tier(Tier.entries[(i / 4).coerceAtMost(4)]).dot
                            },
                            markerFraction = 0.687f,
                        )
                        TcScrubReadout(
                            caption = "average",
                            value = "687",
                            modifier = Modifier.padding(start = 150.dp),
                        )
                    }
                    TcGap(10.dp)
                    Row(Modifier.fillMaxWidth()) {
                        Tier.entries.forEach { tier ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    tier.label,
                                    style = Tc.type.micro,
                                    color = Tc.colors.tier(tier).onSubtle,
                                )
                                Text(
                                    "${tier.range.first}–${tier.range.last}",
                                    style = Tc.type.micro,
                                    color = Tc.colors.inkTertiary,
                                )
                            }
                        }
                    }
                }
            }

            // Both lists sit under every chart, matching the design's shared TcMarketLists.
            TcCard {
                TcCardHeader("Recent borrows")
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    PreviewScreens.liveActivity.forEach { item ->
                        TcIconRow(
                            title = item.address,
                            subtitle = "${item.amount} · ${item.action.lowercase()}",
                            icon = item.icon,
                            tone = item.tone,
                            trailingTertiary = item.ago,
                        )
                    }
                }
            }

            TcCard {
                TcCardHeader("Recent liquidations")
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    PreviewDetail.liquidations.forEach { l ->
                        TcIconRow(
                            title = "Loan ${l.loanId} · ${l.borrower}",
                            subtitle = "recovered ${l.recovered} · written off ${l.writtenOff}",
                            icon = "!",
                            tone = TcTone.DANGER,
                            trailingTertiary = l.ago,
                        )
                    }
                }
            }
        }
    }
}
