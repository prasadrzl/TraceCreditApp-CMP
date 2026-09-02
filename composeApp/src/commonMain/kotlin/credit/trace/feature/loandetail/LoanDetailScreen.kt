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
    // Render the loan we were given, not a hard-coded one.
    val loan = LoanDetails.of(loanId)

    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = "Loan ${loan.id}",
            onBack = onBack,
            chip = { TcStateChip(loan.stateLabel, loan.stateTone) },
        )

        TcScreenBody {
            TcCard {
                TcKeyValueRow("Borrower", "0x3f2a…9c14")
                TcGap(11.dp)
                TcKeyValueRow("Opened", loan.opened)
                TcGap(11.dp)
                TcKeyValueRow("Network", "Base")
                TcGap(11.dp)
                TcKeyValueRow(
                    "Deadline", "",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(loan.deadline, style = Tc.type.numericBody, color = Tc.colors.ink)
                            Text(
                                loan.remaining,
                                style = Tc.type.numericBody,
                                color = if (loan.repayable) Tc.colors.warning else Tc.colors.inkTertiary,
                            )
                        }
                    },
                )
            }

            TcCard {
                Text("LIFECYCLE", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                TcGap(14.dp)
                TcLifecycleStepper(loan.lifecycle)
            }

            TcCard {
                TcCardHeader("Interest accrual", note = loan.elapsed)
                TcGap(14.dp)
                TcCellGrid(
                    listOf(
                        Triple("Principal", loan.principal, null),
                        Triple("Accrued interest", loan.accruedInterest, Tc.colors.warning),
                        Triple("Daily rate", loan.dailyRate, null),
                        Triple("APR", "14.00%", Tc.colors.brand),
                        Triple("Blocks elapsed", loan.blocks, null),
                        Triple("At deadline", loan.projected, null),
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
                        Text("${loan.projected} projected", style = Tc.type.numericCaption, color = Tc.colors.brand)
                    }
                }
            }

            TcCard {
                TcCardHeader("Loan summary")
                TcGap(11.dp)
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    TcKeyValueRow("Principal", loan.principal)
                    TcKeyValueRow("Outstanding", loan.outstanding, valueColor = Tc.colors.brand)
                    TcKeyValueRow(
                        "Interest rate", "",
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("14.00% APR", style = Tc.type.numericBody, color = Tc.colors.ink)
                                TcStateChip("fixed", TcTone.NEUTRAL)
                            }
                        },
                    )
                    TcKeyValueRow("Deadline", loan.deadline)
                    TcKeyValueRow("Grace period", "7d after deadline")
                    TcKeyValueRow("Credit used", loan.creditUsed)
                    TcKeyValueRow("Network", "Base")
                    TcKeyValueRow("Open tx", loan.openTx, valueColor = Tc.colors.brand)
                }
            }

            TcCard {
                val positive = loan.scoreDelta >= 0
                TcCardHeader(
                    "Score impact",
                    note = if (positive) "on full repayment" else "if it defaults",
                )
                TcGap(14.dp)
                TcInsetPanel(
                    background = if (positive) Tc.colors.successSubtle else Tc.colors.dangerSubtle,
                ) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Tc.colors.card),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (positive) "✓" else "!",
                                style = Tc.type.caption,
                                color = if (positive) Tc.colors.success else Tc.colors.danger,
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (positive) "On-time repayment" else "Default penalty",
                                    style = Tc.type.emphasis,
                                    color = Tc.colors.ink,
                                )
                                TcStateChip("projection", if (positive) TcTone.SUCCESS else TcTone.DANGER)
                            }
                            Text(loan.scoreNote, style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                        }
                        Text(
                            (if (positive) "+" else "−") + kotlin.math.abs(loan.scoreDelta) + " pts",
                            style = Tc.type.statValue,
                            color = if (positive) Tc.colors.success else Tc.colors.danger,
                        )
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
                if (loan.state == PreviewData.LoanState.REPAID) {
                    TcCardHeader("Repayment history", note = "1 payment")
                    TcGap(14.dp)
                    TcIconRow(
                        title = "Full repayment",
                        subtitle = "May 21 · block 19,512,004",
                        icon = "✓",
                        tone = TcTone.SUCCESS,
                        trailingPrimary = loan.principal,
                        trailingPrimaryTone = TcTone.SUCCESS,
                    )
                } else {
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
}
