package credit.trace.feature.loandetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody

/**
 * Loan detail — pushed from History and Portfolio, so a back chevron rather than a tab.
 *
 * Repay lives in a bottom sheet behind a sticky bar rather than inline, which keeps the amount
 * field off-screen until it is wanted and leaves the accrual figures as the focus.
 */
@Composable
fun LoanDetailScreen(
    loanId: String = "#42",
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = "Loan $loanId",
            onBack = onBack,
            chip = { TcStateChip("Active", TcTone.SUCCESS) },
        )

        TcScreenBody {
            TcCard {
                TcKeyValueRow("Borrower", "0x3f2a…9c14")
                TcGap(11.dp)
                TcKeyValueRow("Opened", "2026-05-23 14:08 UTC")
                TcGap(11.dp)
                TcKeyValueRow("Network", "Base")
                TcGap(11.dp)
                TcKeyValueRow(
                    "Deadline", "",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(PreviewData.Accrual.DEADLINE, style = Tc.type.numericBody, color = Tc.colors.ink)
                            Text("5d left", style = Tc.type.numericBody, color = Tc.colors.warning)
                        }
                    },
                )
            }

            TcCard {
                Text("LIFECYCLE", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                TcGap(14.dp)
                TcLifecycleStepper(PreviewDetail.lifecycle)
            }

            TcCard {
                TcCardHeader("Interest accrual", note = PreviewData.Accrual.DAYS_ELAPSED)
                TcGap(14.dp)
                TcCellGrid(
                    listOf(
                        Triple("Principal", "$2,400 USDC", null),
                        Triple("Accrued interest", "$23.04 USDC", Tc.colors.warning),
                        Triple("Daily rate", PreviewData.Accrual.DAILY_RATE, null),
                        Triple("APR", "14.00%", Tc.colors.brand),
                        Triple("Blocks elapsed", PreviewData.Accrual.BLOCKS_ELAPSED, null),
                        Triple("At deadline", PreviewData.Accrual.PROJECTED_AT_DEADLINE, null),
                    ),
                )
                TcGap(12.dp)
                TcInsetPanel(background = Tc.colors.brandSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                        Text(
                            "Interest accrues per block. Quoted in USDC at current oracle price.",
                            style = Tc.type.caption,
                            color = Tc.colors.inkSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text("$27.60 projected", style = Tc.type.numericCaption, color = Tc.colors.brand)
                    }
                }
            }

            TcCard {
                TcCardHeader("Loan summary")
                TcGap(11.dp)
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    TcKeyValueRow("Principal", "$2,400 USDC")
                    TcKeyValueRow("Outstanding", "$2,423.04 USDC", valueColor = Tc.colors.brand)
                    TcKeyValueRow(
                        "Interest rate", "",
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("14.00% APR", style = Tc.type.numericBody, color = Tc.colors.ink)
                                TcStateChip("fixed", TcTone.NEUTRAL)
                            }
                        },
                    )
                    TcKeyValueRow("Deadline", PreviewData.Accrual.DEADLINE)
                    TcKeyValueRow("Grace period", "7d after deadline")
                    TcKeyValueRow("Credit used", "$2,400 / $5,000 · 48%")
                    TcKeyValueRow("Network", "Base")
                    TcKeyValueRow("Open tx", "0x8d41…b2e7", valueColor = Tc.colors.brand)
                }
            }

            TcCard {
                TcCardHeader("Score impact", note = "on full repayment")
                TcGap(14.dp)
                TcInsetPanel(background = Tc.colors.successSubtle) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Tc.colors.card),
                            contentAlignment = Alignment.Center,
                        ) { Text("✓", style = Tc.type.caption, color = Tc.colors.success) }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("On-time repayment", style = Tc.type.emphasis, color = Tc.colors.ink)
                                TcStateChip("projection", TcTone.SUCCESS)
                            }
                            Text("Log-scaled · 9th repayment", style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                        }
                        Text("+22 pts", style = Tc.type.statValue, color = Tc.colors.success)
                    }
                }
                TcGap(12.dp)
                TcGradientRail(fraction = 0.945f)
                TcGap(8.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("Gold · 401", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                    Text("Platinum · 601", style = Tc.type.numericMicro, color = Tc.colors.inkTertiary)
                }
                TcGap(4.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text("current: 590", style = Tc.type.numericMicro, color = Tc.colors.ink)
                    Text("−11 pts to Platinum", style = Tc.type.numericMicro, color = Tc.colors.brand)
                }
            }

            TcCard {
                TcCardHeader("Repayment history", note = "0 payments")
                TcEmptyState(
                    icon = "⧗",
                    title = "No repayments yet",
                    body = "This loan was opened recently. Repayments — partial or full — will appear here once they post on-chain.",
                )
            }
        }
    }
}
