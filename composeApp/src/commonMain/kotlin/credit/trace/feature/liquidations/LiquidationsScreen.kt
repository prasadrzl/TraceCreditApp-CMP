package credit.trace.feature.liquidations

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody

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
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(title = "Liquidations", subtitle = "Keeper-driven default recovery", onBack = onBack)

        TcScreenBody {
            PreviewDetail.liquidationStats.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, value, tone) ->
                        TcStatTile(
                            label, value, Modifier.weight(1f),
                            delta = null,
                            deltaTone = tone,
                        )
                    }
                }
            }

            TcCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    if (keeperActive) "Scanning every block for positions below threshold."
                    else "The liquidation keeper is paused until contracts are deployed to Base Sepolia.",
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
                    TcKeyValueRow("Positions scanned", if (keeperActive) "1,247" else "—")
                    TcKeyValueRow("Executed today", if (keeperActive) "3" else "—")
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
                Text(PreviewData.Protocol.RESERVE_FUND, style = Tc.type.hero, color = Tc.colors.ink)
                Text("10% of TVL · DAO-governed", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                TcGap(13.dp)
                TcProgressRail(0.83f, fill = Tc.colors.success)
                TcGap(13.dp)
                TcInsetPanel {
                    TcKeyValueRow("Bad debt absorbed", "$214,300", valueColor = Tc.colors.danger)
                    TcKeyValueRow("Coverage ratio", "5.8×", valueColor = Tc.colors.success)
                }
            }

            TcCard {
                TcCardHeader("Liquidations")
                TcGap(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreviewDetail.liquidations.forEach { l ->
                        TcLoanCard(
                            id = l.loanId,
                            state = "Liquidated",
                            stateTone = TcTone.DANGER,
                            meta = "${l.borrower} · ${l.txHash}",
                            principal = l.recovered,
                            trailing = l.ago,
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
                    PreviewDetail.recoverySplit.map { (_, pct, tone) ->
                        pct.toFloat() to tone.toneColors().first
                    },
                )
                TcGap(13.dp)
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    PreviewDetail.recoverySplit.forEach { (label, pct, tone) ->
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
