package credit.trace.feature.liquidations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.TxHash
import credit.trace.design.*
import credit.trace.domain.model.RecoveryDestination
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.bpsPercent
import credit.trace.feature.compact
import credit.trace.feature.percent
import credit.trace.feature.round
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.whole
import credit.trace.resources.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Liquidations — read-only, so a plain stack.
 *
 * The keeper is disabled today (`KEEPER_ENABLED=false` on the API), so the offline state is
 * designed explicitly. An empty panel with dashes reads as a bug; a stated "keeper offline" with
 * the reason reads as a system working as configured.
 */
@Composable
fun LiquidationsScreen(
    modifier: Modifier = Modifier,
    keeperActive: Boolean = false,
    onBack: () -> Unit = {},
    viewModel: LiquidationsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier, s.reason) { viewModel.refresh() }
        is UiState.Content<LiquidationsUiState> ->
            LiquidationsContent(s.data, keeperActive, onBack, modifier)
    }
}

@Composable
fun LiquidationsContent(
    state: LiquidationsUiState,
    keeperActive: Boolean = false,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = stringResource(Res.string.liquidations_title),
            subtitle = stringResource(Res.string.liquidations_subtitle),
            onBack = onBack,
        )

        TcScreenBody {
            val tiles = listOf(
                Triple(stringResource(Res.string.liquidations_total), state.stats.total.toString(), TcTone.NEUTRAL),
                Triple(
                    stringResource(Res.string.liquidations_total_recovered),
                    state.stats.recovered.compact(),
                    TcTone.SUCCESS,
                ),
                Triple(
                    stringResource(Res.string.liquidations_written_off),
                    state.stats.writtenOff.whole(),
                    TcTone.DANGER,
                ),
                Triple(
                    stringResource(Res.string.liquidations_last_24h),
                    state.stats.last24h.toString(),
                    TcTone.NEUTRAL,
                ),
            )
            tiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, value, tone) ->
                        TcStatTile(
                            label,
                            value,
                            Modifier.weight(1f),
                            delta = null,
                            deltaTone = tone,
                        )
                    }
                }
            }

            TcCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(7.dp).clip(CircleShape)
                            .background(if (keeperActive) Tc.colors.success else Tc.colors.inkTertiary),
                    )
                    Text(
                        if (keeperActive) {
                            stringResource(
                                Res.string.liquidations_keeper_active,
                            )
                        } else {
                            stringResource(Res.string.liquidations_keeper_offline)
                        },
                        style = Tc.type.sectionTitle,
                        color = Tc.colors.ink,
                    )
                }
                TcGap(6.dp)
                Text(
                    if (keeperActive) {
                        stringResource(Res.string.liquidations_keeper_scanning)
                    } else {
                        stringResource(Res.string.liquidations_keeper_paused)
                    },
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                )
                TcGap(Tc.dimens.sectionGap)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(Tc.dimens.sectionGap)
                Column(
                    Modifier.alpha(if (keeperActive) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TcKeyValueRow(
                        stringResource(Res.string.liquidations_last_run),
                        if (keeperActive) state.lastKeeperRun?.ago() ?: "\u2014" else "\u2014",
                    )
                    TcKeyValueRow(
                        stringResource(Res.string.liquidations_positions_scanned),
                        if (keeperActive) state.atRisk.size.toString() else "—",
                    )
                    TcKeyValueRow(
                        stringResource(Res.string.liquidations_executed_today),
                        if (keeperActive) state.stats.last24h.toString() else "—",
                    )
                }
                if (!keeperActive) {
                    TcGap(Tc.dimens.sectionGap)
                    TcInsetPanel(background = Tc.colors.warningSubtle) {
                        Text(
                            stringResource(Res.string.liquidations_paused_note),
                            style = Tc.type.caption,
                            color = Tc.colors.warning,
                        )
                    }
                }
            }

            TcCard {
                Text(
                    stringResource(Res.string.liquidations_reserve_fund_caps),
                    style = Tc.type.microLabel,
                    color = Tc.colors.inkTertiary,
                )
                Text(state.terms.reserveFund.compact(), style = Tc.type.hero, color = Tc.colors.ink)
                Text(
                    stringResource(Res.string.liquidations_reserve_note, state.terms.reserveFactorBps.bpsPercent(0)),
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                )
                TcGap(13.dp)
                TcProgressRail(0.83f, fill = Tc.colors.success)
                TcGap(13.dp)
                TcInsetPanel {
                    TcKeyValueRow(
                        stringResource(Res.string.liquidations_bad_debt_absorbed),
                        state.stats.writtenOff.whole(),
                        valueColor = Tc.colors.danger,
                    )
                    TcKeyValueRow(
                        stringResource(Res.string.liquidations_coverage_ratio),
                        state.coverageRatio?.let { stringResource(Res.string.liquidations_coverage, it.round(1)) }
                            ?: "\u2014",
                        valueColor = Tc.colors.success,
                    )
                }
            }

            TcCard {
                TcCardHeader(stringResource(Res.string.liquidations_title))
                TcGap(Tc.dimens.sectionGap)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.recent.forEach { l ->
                        TcLoanCard(
                            id = l.loanId,
                            state = stringResource(Res.string.loan_state_liquidated),
                            stateTone = TcTone.DANGER,
                            meta = stringResource(
                                Res.string.liquidations_meta,
                                l.borrower.short(),
                                TxHash(l.txHash).short(),
                            ),
                            principal = l.recovered.whole(),
                            trailing = l.occurredAt.ago(),
                            repaidFraction = 1f,
                            interest = null,
                        )
                    }
                }
            }

            TcCard {
                TcCardHeader(stringResource(Res.string.liquidations_where_funds_go))
                TcGap(13.dp)
                TcStackedBar(
                    state.stats.recoverySplit.mapIndexed { i, share ->
                        share.percent.toFloat() to splitTones[i % splitTones.size].toneColors().first
                    },
                )
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    state.stats.recoverySplit.forEachIndexed { i, share ->
                        val tone = splitTones[i % splitTones.size]
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(tone.toneColors().first))
                            Text(
                                share.destination.label(),
                                style = Tc.type.caption,
                                color = Tc.colors.ink,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                share.percent.percent(),
                                style = Tc.type.numericCaption,
                                color = Tc.colors.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Colours for the recovery split, in order.
 *
 * The domain says where recovered value goes and in what proportion; that the pool's share reads
 * green and the keeper's amber is a design choice, so it stays on this side of the boundary.
 */
private val splitTones = listOf(TcTone.SUCCESS, TcTone.BRAND, TcTone.WARNING)

@Composable
private fun RecoveryDestination.label(): String = stringResource(
    when (this) {
        RecoveryDestination.POOL -> Res.string.liquidations_bucket_pool
        RecoveryDestination.RESERVE -> Res.string.liquidations_bucket_reserve
        RecoveryDestination.KEEPER -> Res.string.liquidations_bucket_keeper
    },
)
