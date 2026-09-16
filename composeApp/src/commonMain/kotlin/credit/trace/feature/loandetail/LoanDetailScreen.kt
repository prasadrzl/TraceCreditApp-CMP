package credit.trace.feature.loandetail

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import credit.trace.chain.ChainEnv
import credit.trace.design.*
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LoanState
import credit.trace.feature.UiState
import credit.trace.feature.bpsPercent
import credit.trace.feature.label
import credit.trace.feature.longDate
import credit.trace.feature.money
import credit.trace.feature.openedLabel
import credit.trace.feature.remainingLabel
import credit.trace.feature.shortDate
import credit.trace.feature.states.NetworkError
import credit.trace.feature.states.PortfolioSkeleton
import credit.trace.feature.tone
import credit.trace.feature.whole
import credit.trace.ui.TcDetailBar
import credit.trace.ui.TcScreenBody
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
    // Keyed on the id, so navigating to a different loan gets a different ViewModel rather than
    // a stale one that happens to still be in scope.
    viewModel: LoanDetailViewModel = koinViewModel(key = loanId) { parametersOf(loanId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (val s = state) {
        is UiState.Loading -> PortfolioSkeleton(modifier)
        is UiState.Error -> NetworkError(modifier) { viewModel.refresh() }
        is UiState.Content<LoanDetailUiState> -> LoanDetailContent(s.data, onBack, modifier)
    }
}

@Composable
fun LoanDetailContent(state: LoanDetailUiState, onBack: () -> Unit = {}, modifier: Modifier = Modifier) {
    val loan = state.loan
    val accrual = loan.accrual

    val chain = koinInject<ChainEnv>()
    Column(modifier.verticalScroll(rememberScrollState())) {
        TcDetailBar(
            title = "Loan ${loan.id}",
            onBack = onBack,
            chip = { TcStateChip(loan.state.label(), loan.state.tone()) },
        )

        TcScreenBody {
            TcCard {
                TcKeyValueRow("Borrower", loan.borrower?.short() ?: "—")
                TcGap(11.dp)
                TcKeyValueRow("Opened", loan.openedAt?.longDate() ?: loan.openedLabel())
                TcGap(11.dp)
                TcKeyValueRow("Network", chain.label)
                TcGap(11.dp)
                TcKeyValueRow(
                    "Deadline",
                    "",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(loan.deadline.longDate(), style = Tc.type.numericBody, color = Tc.colors.ink)
                            Text(
                                loan.remainingLabel(),
                                style = Tc.type.numericBody,
                                color = if (loan.isSettled) Tc.colors.inkTertiary else Tc.colors.warning,
                            )
                        }
                    },
                )
            }

            TcCard {
                Text("LIFECYCLE", style = Tc.type.microLabel, color = Tc.colors.inkTertiary)
                TcGap(14.dp)
                TcLifecycleStepper(loan.lifecycleSteps())
            }

            TcCard {
                TcCardHeader("Interest accrual", note = loan.elapsedNote())
                TcGap(14.dp)
                TcCellGrid(
                    listOf(
                        Triple("Principal", loan.principal.money(), null),
                        Triple("Accrued interest", loan.accruedInterest.money(), Tc.colors.warning),
                        Triple("Daily rate", accrual?.dailyRate?.money()?.plus(" / day") ?: "—", null),
                        Triple("APR", (accrual?.aprBps ?: state.credit.interestRateBps).bpsPercent(2), Tc.colors.brand),
                        Triple("Blocks elapsed", accrual?.blocksElapsed?.toString() ?: "—", null),
                        Triple("At deadline", accrual?.projectedTotal?.money() ?: "—", null),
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
                        Text(
                            "${accrual?.projectedTotal?.money() ?: "—"} projected",
                            style = Tc.type.numericCaption,
                            color = Tc.colors.brand,
                        )
                    }
                }
            }

            TcCard {
                TcCardHeader("Loan summary")
                TcGap(11.dp)
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    TcKeyValueRow("Principal", loan.principal.money())
                    TcKeyValueRow("Outstanding", loan.outstanding.money(), valueColor = Tc.colors.brand)
                    TcKeyValueRow(
                        "Interest rate",
                        "",
                        trailing = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    (accrual?.aprBps ?: state.credit.interestRateBps).bpsPercent(2) + " APR",
                                    style = Tc.type.numericBody,
                                    color = Tc.colors.ink,
                                )
                                TcStateChip("fixed", TcTone.NEUTRAL)
                            }
                        },
                    )
                    TcKeyValueRow("Deadline", loan.deadline.longDate())
                    TcKeyValueRow("Grace period", "${accrual?.gracePeriodDays ?: 7}d after deadline")
                    TcKeyValueRow(
                        "Credit used",
                        "${state.credit.used.whole()} / ${state.credit.limit.whole()}",
                    )
                    TcKeyValueRow("Network", chain.label)
                    TcKeyValueRow("Open tx", loan.openTxHash ?: "—", valueColor = Tc.colors.brand)
                }
            }

            TcCard {
                val scoreDelta = loan.scoreDelta ?: 0
                val positive = scoreDelta >= 0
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (positive) "On-time repayment" else "Default penalty",
                                    style = Tc.type.emphasis,
                                    color = Tc.colors.ink,
                                )
                                TcStateChip("projection", if (positive) TcTone.SUCCESS else TcTone.DANGER)
                            }
                            Text(state.scoreNote, style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                        }
                        Text(
                            (if (positive) "+" else "−") + kotlin.math.abs(scoreDelta) + " pts",
                            style = Tc.type.statValue,
                            color = if (positive) Tc.colors.success else Tc.colors.danger,
                        )
                    }
                }
                TcGap(12.dp)
                TcGradientRail(fraction = state.tierProgress)
                TcGap(8.dp)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    val tier = state.reputation.tier
                    Text(
                        "${tier.label} · ${tier.range.first}",
                        style = Tc.type.numericMicro,
                        color = Tc.colors.inkTertiary,
                    )
                    tier.next?.let {
                        Text(
                            "${it.label} · ${it.range.first}",
                            style = Tc.type.numericMicro,
                            color = Tc.colors.inkTertiary,
                        )
                    }
                }
            }

            TcCard {
                if (loan.state == LoanState.REPAID) {
                    TcCardHeader("Repayment history", note = "1 payment")
                    TcGap(14.dp)
                    TcIconRow(
                        title = "Full repayment",
                        subtitle = "May 21 · block 19,512,004",
                        icon = "✓",
                        tone = TcTone.SUCCESS,
                        trailingPrimary = loan.principal.money(),
                        trailingPrimaryTone = TcTone.SUCCESS,
                    )
                } else {
                    TcCardHeader("Repayment history", note = "0 payments")
                    TcEmptyState(
                        icon = "⧗",
                        title = "No repayments yet",
                        body = "This loan was opened recently. Repayments — partial or full — will appear here " +
                            "once they post on-chain.",
                    )
                }
            }
        }
    }
}

/**
 * Lifecycle steps, derived from the loan's state.
 *
 * The stepper used to be a hand-written list per loan, which is how a repaid loan ended up showing
 * "Active" as its current step. Deriving it means a loan can only ever draw the stepper its own
 * state implies.
 */
private fun Loan.lifecycleSteps(): List<LifecycleStep> {
    fun state(step: LoanState): StepState = when {
        step == this.state -> StepState.CURRENT
        step.ordinal < this.state.ordinal || (isSettled && step == LoanState.ACTIVE) -> StepState.DONE
        else -> StepState.PENDING
    }
    return listOf(
        LifecycleStep("Requested", openedAt?.shortDate() ?: "—", StepState.DONE),
        LifecycleStep(
            "Active",
            if (state(LoanState.ACTIVE) == StepState.CURRENT) remainingLabel() else "—",
            state(LoanState.ACTIVE),
        ),
        LifecycleStep(
            "Grace",
            if (state(LoanState.GRACE) == StepState.CURRENT) remainingLabel() else "—",
            state(LoanState.GRACE),
        ),
        LifecycleStep("Defaulted", state = state(LoanState.DEFAULTED)),
        LifecycleStep(
            "Repaid",
            if (this.state == LoanState.REPAID) deadline.shortDate() else "—",
            if (this.state ==
                LoanState.REPAID
            ) {
                StepState.DONE
            } else {
                StepState.PENDING
            },
        ),
    )
}

/** "within term" / "past deadline" / "settled" — the accrual card's note. */
private fun Loan.elapsedNote(): String = when {
    isSettled -> "settled"
    (remaining(credit.trace.feature.now()) ?: kotlin.time.Duration.ZERO).isNegative() -> "past deadline"
    else -> "within term"
}
