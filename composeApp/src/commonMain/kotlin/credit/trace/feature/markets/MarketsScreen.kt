package credit.trace.feature.markets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.ChainEnv
import credit.trace.design.Tc
import credit.trace.design.TcAreaStack
import credit.trace.design.TcAxisLabels
import credit.trace.design.TcCard
import credit.trace.design.TcCardHeader
import credit.trace.design.TcGap
import credit.trace.design.TcGroupedBars
import credit.trace.design.TcHistogram
import credit.trace.design.TcIconRow
import credit.trace.design.TcLegend
import credit.trace.design.TcRateCurve
import credit.trace.design.TcScrubReadout
import credit.trace.design.TcSegmentedControl
import credit.trace.design.TcTone
import credit.trace.domain.model.Tier
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.axisTicks
import credit.trace.feature.bpsPercent
import credit.trace.feature.compact
import credit.trace.feature.glyph
import credit.trace.feature.shortDate
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.tone
import credit.trace.feature.whole
import credit.trace.ui.TcBarChip
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatStrip
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Markets — reached from the app-bar overflow.
 *
 * Four charts behind a segmented control rather than stacked, which keeps the screen roughly one
 * viewport deep. Every chart that carried a Recharts hover tooltip gets a pinned readout instead.
 */
@Composable
fun MarketsScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    viewModel: MarketsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val chart by viewModel.tab.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.refresh() }
        is UiState.Content<MarketsUiState> ->
            MarketsContent(s.data, chart, viewModel::selectTab, onBack, modifier)
    }
}

@Composable
fun MarketsContent(
    state: MarketsUiState,
    chart: Int,
    onSelectChart: (Int) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val chain = koinInject<ChainEnv>()
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = "Markets",
            onBack = onBack,
            actions = { TcBarChip("USDC · ${chain.label}") },
        )
        TcStatStrip(
            listOf(
                "TVL" to state.stats.tvl.compact(),
                "Borrowed" to state.stats.borrowed.compact(),
                "Utilisation" to state.stats.utilisationBps.bpsPercent(),
                "Avg score" to state.stats.averageScore.toString(),
                "Borrowers" to state.stats.activeBorrowers.toString(),
            ),
        )
        TcGap(12.dp)

        TcScreenBody {
            TcSegmentedControl(marketTabs, chart, onSelectChart, compact = true)

            when (chart) {
                0 -> TcCard {
                    TcCardHeader("Interest rate curve", note = "APR vs utilisation")
                    TcGap(12.dp)
                    Box {
                        TcRateCurve(
                            kinkFraction = state.stats.kinkBps / 10_000f,
                            capFraction = state.stats.capBps / 10_000f,
                            currentFraction = state.stats.utilisation,
                        )
                        TcScrubReadout(
                            caption = "drag to explore the curve",
                            value = "${state.stats.utilisationBps.bpsPercent()} util · 14.00% APR",
                            modifier = Modifier.padding(start = 40.dp, top = 40.dp),
                        )
                    }
                    TcGap(8.dp)
                    TcAxisLabels(listOf("0%", "50%", "100%"))
                    TcGap(10.dp)
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
                        Text(
                            "KINK ${state.stats.kinkBps / 100}%",
                            style = Tc.type.microLabel,
                            color = Tc.colors.warning,
                        )
                        Text("CAP ${state.stats.capBps / 100}%", style = Tc.type.microLabel, color = Tc.colors.danger)
                    }
                }

                1 -> TcCard {
                    TcCardHeader("Pool depth", note = "30 days")
                    TcGap(12.dp)
                    TcAreaStack(state.depth.supplied, state.depth.borrowed)
                    TcGap(8.dp)
                    TcAxisLabels(
                        state.depth.dates.map {
                            it.shortDate()
                        }.axisTicks(count = 4).ifEmpty { listOf("D-29", "Today") },
                    )
                    TcGap(12.dp)
                    TcLegend(
                        listOf(
                            "Supplied ${state.depth.latestSupplied?.millions() ?: state.stats.tvl.compact()}" to
                                Tc.colors.success,
                            "Borrowed ${state.depth.latestBorrowed?.millions() ?: state.stats.borrowed.compact()}" to
                                Tc.colors.brand,
                        ),
                    )
                }

                2 -> TcCard {
                    TcCardHeader("Borrow & repay volume", note = "30 days")
                    TcGap(14.dp)
                    TcGroupedBars(state.volume.map { it.borrow to it.repay }, height = 140.dp)
                    TcGap(8.dp)
                    TcAxisLabels(state.volume.map { it.date.shortDate() }.axisTicks())
                    TcGap(12.dp)
                    TcLegend(listOf("Borrow" to Tc.colors.brand, "Repay" to Tc.colors.success))
                }

                else -> TcCard {
                    TcCardHeader("Score distribution", note = "50-pt buckets")
                    TcGap(12.dp)
                    Box {
                        TcHistogram(
                            buckets = state.depth.distribution.mapIndexed { i, v ->
                                v to Tc.colors.tier(Tier.entries[(i / 4).coerceAtMost(4)]).dot
                            },
                            markerFraction = state.stats.averageScore / 1000f,
                        )
                        TcScrubReadout(
                            caption = "average",
                            value = state.stats.averageScore.toString(),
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
                    state.recentBorrows.forEach { item ->
                        TcIconRow(
                            title = item.counterparty?.short() ?: item.reference.orEmpty(),
                            subtitle = "${item.amount?.compact()} · ${item.kind.name.lowercase()}",
                            icon = item.kind.glyph(),
                            tone = item.kind.tone(),
                            trailingTertiary = item.occurredAt.ago(),
                        )
                    }
                }
            }

            TcCard {
                TcCardHeader("Recent liquidations")
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    state.recentLiquidations.forEach { l ->
                        TcIconRow(
                            title = "Loan ${l.loanId} · ${l.borrower.short()}",
                            subtitle = "recovered ${l.recovered.whole()} · written off ${l.writtenOff.whole()}",
                            icon = "!",
                            tone = TcTone.DANGER,
                            trailingTertiary = l.occurredAt.ago(),
                        )
                    }
                }
            }
        }
    }
}

private fun Float.millions(): String = "$" + ((this * 100).toInt() / 100.0) + "M"

/** Chart tabs and axis ticks are UI copy, so they live with the screen, not in the domain. */
private val marketTabs = listOf("Rates", "Depth", "Volume", "Distribution")
