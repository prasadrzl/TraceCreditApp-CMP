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
import credit.trace.feature.UiState
import credit.trace.feature.ago
import credit.trace.feature.compact
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.whole
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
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
        is UiState.Error -> NetworkError(modifier) { viewModel.refresh() }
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
        TcDetailBar(title = "Liquidations", subtitle = "Keeper-driven default recovery", onBack = onBack)

        TcScreenBody {
            val tiles = listOf(
                Triple("Total liquidations", state.stats.total.toString(), TcTone.NEUTRAL),
                Triple("Total recovered", state.stats.recovered.compact(), TcTone.SUCCESS),
                Triple("Written off", state.stats.writtenOff.whole(), TcTone.DANGER),
                Triple("Last 24h", state.stats.last24h.toString(), TcTone.NEUTRAL),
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
                        if (keeperActive) "Keeper active" else "Keeper offline",
                        style = Tc.type.sectionTitle,
                        color = Tc.colors.ink,
                    )
                }
                TcGap(6.dp)
                Text(
                    if (keeperActive) {
                        "Scanning every block for positions below threshold."
                    } else {
                        "The liquidation keeper is paused until contracts are deployed to Base Sepolia."
                    },
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                )
                TcGap(14.dp)
                Box(Modifier.fillMaxWidth().height(Tc.dimens.hairline).background(Tc.colors.line))
                TcGap(14.dp)
                Column(
                    Modifier.alpha(if (keeperActive) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TcKeyValueRow("Last run", if (keeperActive) "42s ago" else "—")
                    TcKeyValueRow("Positions scanned", if (keeperActive) state.atRisk.size.toString() else "—")
                    TcKeyValueRow("Executed today", if (keeperActive) state.stats.last24h.toString() else "—")
                }
                if (!keeperActive) {
                    TcGap(14.dp)
                    TcInsetPanel(background = Tc.colors.warningSubtle) {
                        Text(
                            "At-risk positions are still tracked. Liquidations will resume automatically when the keeper is re-enabled.",
                            style = Tc.type.caption,
                            color = Tc.colors.warning,
                        )
                    }
                }
            }

            TcCard {
                Text("RESERVE FUND", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                Text(reserveFund.compact(), style = Tc.type.hero, color = Tc.colors.ink)
                Text("10% of TVL · DAO-governed", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                TcGap(13.dp)
                TcProgressRail(0.83f, fill = Tc.colors.success)
                TcGap(13.dp)
                TcInsetPanel {
                    TcKeyValueRow("Bad debt absorbed", state.stats.writtenOff.whole(), valueColor = Tc.colors.danger)
                    TcKeyValueRow("Coverage ratio", "5.8×", valueColor = Tc.colors.success)
                }
            }

            TcCard {
                TcCardHeader("Liquidations")
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.recent.forEach { l ->
                        TcLoanCard(
                            id = l.loanId,
                            state = "Liquidated",
                            stateTone = TcTone.DANGER,
                            meta = "${l.borrower.short()} · ${TxHash(l.txHash).short()}",
                            principal = l.recovered.whole(),
                            trailing = l.occurredAt.ago(),
                            repaidFraction = 1f,
                            interest = null,
                        )
                    }
                }
            }

            TcCard {
                TcCardHeader("Where recovered funds go")
                TcGap(13.dp)
                TcStackedBar(
                    state.stats.recoverySplit.mapIndexed { i, (_, pct) ->
                        pct.toFloat() to splitTones[i % splitTones.size].toneColors().first
                    },
                )
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    state.stats.recoverySplit.forEachIndexed { i, (label, pct) ->
                        val tone = splitTones[i % splitTones.size]
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(tone.toneColors().first))
                            Text(label, style = Tc.type.caption, color = Tc.colors.ink, modifier = Modifier.weight(1f))
                            Text("$pct%", style = Tc.type.numericCaption, color = Tc.colors.ink)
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

/** Reserve fund — DAO-governed, not part of the liquidation stats the keeper reports. */
private val reserveFund = credit.trace.chain.Usdc.ofUnits("1240000")
