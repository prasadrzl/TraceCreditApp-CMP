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
import credit.trace.feature.verb
import credit.trace.feature.whole
import credit.trace.resources.*
import credit.trace.ui.TcBarChip
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import credit.trace.ui.TcStatStrip
import org.jetbrains.compose.resources.stringResource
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
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.refresh() }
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
            title = stringResource(Res.string.markets_title),
            onBack = onBack,
            actions = { TcBarChip(stringResource(Res.string.markets_chain_chip, chain.label)) },
        )
        TcStatStrip(
            listOf(
                stringResource(Res.string.markets_tvl) to state.stats.tvl.compact(),
                stringResource(Res.string.label_borrowed) to state.stats.borrowed.compact(),
                stringResource(Res.string.markets_utilisation) to state.stats.utilisationBps.bpsPercent(),
                stringResource(Res.string.markets_avg_score) to state.stats.averageScore.toString(),
                stringResource(Res.string.markets_borrowers) to state.stats.activeBorrowers.toString(),
            ),
        )
        TcGap(Tc.dimens.cardGap)

        TcScreenBody {
            TcSegmentedControl(marketTabs.map { stringResource(it) }, chart, onSelectChart, compact = true)

            when (chart) {
                0 -> TcCard {
                    TcCardHeader(
                        stringResource(Res.string.markets_rate_curve),
                        note = stringResource(Res.string.markets_apr_vs_utilisation),
                    )
                    TcGap(Tc.dimens.cardGap)
                    Box {
                        TcRateCurve(
                            kinkFraction = state.stats.kinkBps / 10_000f,
                            capFraction = state.stats.capBps / 10_000f,
                            currentFraction = state.stats.utilisation,
                        )
                        TcScrubReadout(
                            caption = stringResource(Res.string.markets_drag_curve),
                            value = state.borrowRateRange?.let { (lo, hi) ->
                                stringResource(
                                    Res.string.markets_curve_readout,
                                    state.stats.utilisationBps.bpsPercent(),
                                    stringResource(Res.string.lend_apr_range, lo.bpsPercent(), hi.bpsPercent()),
                                )
                            } ?: state.stats.utilisationBps.bpsPercent(),
                            modifier = Modifier.padding(start = 40.dp, top = 40.dp),
                        )
                    }
                    TcGap(8.dp)
                    TcAxisLabels(listOf("0%", "50%", "100%"))
                    TcGap(10.dp)
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
                        Text(
                            stringResource(Res.string.markets_kink_caps, state.stats.kinkBps.bpsPercent(0)),
                            style = Tc.type.microLabel,
                            color = Tc.colors.warning,
                        )
                        Text(
                            stringResource(Res.string.markets_cap_caps, state.stats.capBps.bpsPercent(0)),
                            style = Tc.type.microLabel,
                            color = Tc.colors.danger,
                        )
                    }
                }

                1 -> TcCard {
                    TcCardHeader(
                        stringResource(Res.string.markets_pool_depth),
                        note = stringResource(Res.string.note_30_days),
                    )
                    TcGap(Tc.dimens.cardGap)
                    TcAreaStack(state.depth.supplied, state.depth.borrowed)
                    TcGap(8.dp)
                    TcAxisLabels(
                        state.depth.dates.map {
                            it.shortDate()
                        }.axisTicks(count = 4).ifEmpty {
                            listOf(stringResource(Res.string.axis_d29), stringResource(Res.string.axis_today))
                        },
                    )
                    TcGap(Tc.dimens.cardGap)
                    TcLegend(
                        listOf(
                            stringResource(
                                Res.string.markets_supplied_legend,
                                state.depth.latestSupplied?.millions() ?: state.stats.tvl.compact(),
                            ) to
                                Tc.colors.success,
                            stringResource(
                                Res.string.markets_borrowed_legend,
                                state.depth.latestBorrowed?.millions() ?: state.stats.borrowed.compact(),
                            ) to
                                Tc.colors.brand,
                        ),
                    )
                }

                2 -> TcCard {
                    TcCardHeader(
                        stringResource(Res.string.markets_volume_title),
                        note = stringResource(Res.string.note_30_days),
                    )
                    TcGap(Tc.dimens.sectionGap)
                    TcGroupedBars(state.volume.map { it.borrow to it.repay }, height = 140.dp)
                    TcGap(8.dp)
                    TcAxisLabels(state.volume.map { it.date.shortDate() }.axisTicks())
                    TcGap(Tc.dimens.cardGap)
                    TcLegend(
                        listOf(
                            stringResource(Res.string.label_borrow) to Tc.colors.brand,
                            stringResource(Res.string.label_repay) to Tc.colors.success,
                        ),
                    )
                }

                else -> TcCard {
                    TcCardHeader(
                        stringResource(Res.string.markets_score_distribution),
                        note = stringResource(Res.string.markets_buckets_note),
                    )
                    TcGap(Tc.dimens.cardGap)
                    Box {
                        TcHistogram(
                            buckets = state.depth.distribution.mapIndexed { i, v ->
                                v to Tc.colors.tier(Tier.entries[(i / 4).coerceAtMost(4)]).dot
                            },
                            markerFraction = state.stats.averageScore / 1000f,
                        )
                        TcScrubReadout(
                            caption = stringResource(Res.string.markets_average),
                            value = state.stats.averageScore.toString(),
                            modifier = Modifier.padding(start = 150.dp),
                        )
                    }
                    TcGap(10.dp)
                    Row(Modifier.fillMaxWidth()) {
                        Tier.entries.forEach { tier ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    tier.protocolName,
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
                TcCardHeader(stringResource(Res.string.markets_recent_borrows))
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    state.recentBorrows.forEach { item ->
                        TcIconRow(
                            title = item.counterparty?.short() ?: item.reference.orEmpty(),
                            // item.kind.name would put a Kotlin enum constant on screen, untranslated
                            // and upper-snake-cased; verb() is the same fact phrased for a reader.
                            subtitle = stringResource(
                                Res.string.markets_borrow_detail,
                                item.amount?.compact() ?: "\u2014",
                                item.kind.verb(),
                            ),
                            icon = item.kind.glyph(),
                            tone = item.kind.tone(),
                            trailingTertiary = item.occurredAt.ago(),
                        )
                    }
                }
            }

            TcCard {
                TcCardHeader(stringResource(Res.string.markets_recent_liquidations))
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    state.recentLiquidations.forEach { l ->
                        TcIconRow(
                            title = stringResource(Res.string.markets_loan_of, l.loanId, l.borrower.short()),
                            subtitle = stringResource(
                                Res.string.markets_liquidation_detail,
                                l.recovered.whole(),
                                l.writtenOff.whole(),
                            ),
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

@Composable
private fun Float.millions(): String =
    stringResource(Res.string.markets_millions, ((this * 100).toInt() / 100.0).toString())

/** Chart tabs and axis ticks are UI copy, so they live with the screen, not in the domain. */
private val marketTabs = listOf(
    Res.string.markets_tab_rates,
    Res.string.markets_tab_depth,
    Res.string.markets_tab_volume,
    Res.string.markets_tab_distribution,
)
