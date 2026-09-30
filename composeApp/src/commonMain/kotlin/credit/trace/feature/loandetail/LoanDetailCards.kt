package credit.trace.feature.loandetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import credit.trace.design.*
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LoanState
import credit.trace.feature.bpsPercent
import credit.trace.feature.longDate
import credit.trace.feature.money
import credit.trace.feature.openedLabel
import credit.trace.feature.remainingLabel
import credit.trace.feature.shortDate
import credit.trace.feature.signedPoints
import credit.trace.feature.whole
import credit.trace.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * The loan detail cards.
 *
 * One card per question a borrower asks about a loan — what it is, where it is in its lifecycle,
 * what it costs, what it does to their score — so the screen file holds the order, not the detail.
 */

@Composable
internal fun FactsCard(loan: Loan, chainLabel: String) {
    TcCard {
        TcKeyValueRow(stringResource(Res.string.loan_borrower), loan.borrower?.short() ?: "—")
        TcGap(11.dp)
        TcKeyValueRow(stringResource(Res.string.loan_opened), loan.openedAt?.longDate() ?: loan.openedLabel())
        TcGap(11.dp)
        TcKeyValueRow(stringResource(Res.string.label_network), chainLabel)
        TcGap(11.dp)
        TcKeyValueRow(
            stringResource(Res.string.label_deadline),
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
}

@Composable
internal fun LifecycleCard(loan: Loan) {
    TcCard {
        Text(
            stringResource(Res.string.loan_lifecycle_caps),
            style = Tc.type.microLabel,
            color = Tc.colors.inkTertiary,
        )
        TcGap(Tc.dimens.sectionGap)
        TcLifecycleStepper(loan.lifecycleSteps())
    }
}

@Composable
internal fun InterestAccrualCard(loan: Loan, state: LoanDetailUiState) {
    val accrual = loan.accrual
    TcCard {
        TcCardHeader(stringResource(Res.string.loan_interest_accrual), note = loan.elapsedNote())
        TcGap(Tc.dimens.sectionGap)
        TcCellGrid(
            listOf(
                Triple(stringResource(Res.string.label_principal), loan.principal.money(), null),
                Triple(
                    stringResource(Res.string.loan_accrued_interest),
                    loan.accruedInterest.money(),
                    Tc.colors.warning,
                ),
                Triple(
                    stringResource(Res.string.loan_daily_rate),
                    accrual?.dailyRate?.let {
                        stringResource(Res.string.loan_per_day, it.money())
                    } ?: "—",
                    null,
                ),
                Triple(
                    stringResource(Res.string.label_apr),
                    (accrual?.aprBps ?: state.credit.interestRateBps).bpsPercent(2),
                    Tc.colors.brand,
                ),
                Triple(
                    stringResource(Res.string.loan_blocks_elapsed),
                    accrual?.blocksElapsed?.toString() ?: "—",
                    null,
                ),
                Triple(
                    stringResource(Res.string.loan_at_deadline),
                    accrual?.projectedTotal?.money() ?: "—",
                    null,
                ),
            ),
        )
        TcGap(Tc.dimens.cardGap)
        TcInsetPanel(background = Tc.colors.brandSubtle) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                Text(
                    stringResource(Res.string.loan_accrual_note),
                    style = Tc.type.caption,
                    color = Tc.colors.inkSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(Res.string.loan_projected, accrual?.projectedTotal?.money() ?: "—"),
                    style = Tc.type.numericCaption,
                    color = Tc.colors.brand,
                )
            }
        }
    }
}

@Composable
internal fun LoanSummaryCard(loan: Loan, state: LoanDetailUiState, chainLabel: String) {
    val accrual = loan.accrual
    TcCard {
        TcCardHeader(stringResource(Res.string.loan_summary))
        TcGap(11.dp)
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            TcKeyValueRow(stringResource(Res.string.label_principal), loan.principal.money())
            TcKeyValueRow(
                stringResource(Res.string.loan_outstanding),
                loan.outstanding.money(),
                valueColor = Tc.colors.brand,
            )
            TcKeyValueRow(
                stringResource(Res.string.label_interest_rate),
                "",
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(
                                Res.string.apr_value,
                                (
                                    accrual?.aprBps
                                        ?: state.credit.interestRateBps
                                    ).bpsPercent(2),
                            ),
                            style = Tc.type.numericBody,
                            color = Tc.colors.ink,
                        )
                        TcStateChip(stringResource(Res.string.loan_rate_fixed), TcTone.NEUTRAL)
                    }
                },
            )
            TcKeyValueRow(stringResource(Res.string.label_deadline), loan.deadline.longDate())
            TcKeyValueRow(
                stringResource(Res.string.label_grace_period),
                stringResource(
                    Res.string.loan_grace_after_deadline,
                    accrual?.gracePeriodDays ?: 7,
                ),
            )
            TcKeyValueRow(
                stringResource(Res.string.label_credit_used),
                stringResource(
                    Res.string.loan_used_of_limit,
                    state.credit.used.whole(),
                    state.credit.limit.whole(),
                ),
            )
            TcKeyValueRow(stringResource(Res.string.label_network), chainLabel)
            TcKeyValueRow(
                stringResource(Res.string.loan_open_tx),
                loan.openTxHash ?: "—",
                valueColor = Tc.colors.brand,
            )
        }
    }
}

@Composable
internal fun ScoreImpactCard(loan: Loan, state: LoanDetailUiState) {
    TcCard {
        val scoreDelta = loan.scoreDelta ?: 0
        val positive = scoreDelta >= 0
        TcCardHeader(
            stringResource(Res.string.loan_score_impact),
            note = if (positive) {
                stringResource(
                    Res.string.loan_on_full_repayment,
                )
            } else {
                stringResource(Res.string.loan_if_it_defaults)
            },
        )
        TcGap(Tc.dimens.sectionGap)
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
                            if (positive) {
                                stringResource(
                                    Res.string.loan_on_time_repayment,
                                )
                            } else {
                                stringResource(Res.string.loan_default_penalty)
                            },
                            style = Tc.type.emphasis,
                            color = Tc.colors.ink,
                        )
                        TcStateChip(
                            stringResource(Res.string.loan_projection_chip),
                            if (positive) TcTone.SUCCESS else TcTone.DANGER,
                        )
                    }
                    Text(state.scoreNote(), style = Tc.type.numericMicro, color = Tc.colors.inkSecondary)
                }
                Text(
                    scoreDelta.signedPoints(),
                    style = Tc.type.statValue,
                    color = if (positive) Tc.colors.success else Tc.colors.danger,
                )
            }
        }
        TcGap(Tc.dimens.cardGap)
        TcGradientRail(fraction = state.tierProgress)
        TcGap(8.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            val tier = state.reputation.tier
            Text(
                stringResource(Res.string.reputation_tier_floor, tier.protocolName, tier.range.first),
                style = Tc.type.numericMicro,
                color = Tc.colors.inkTertiary,
            )
            tier.next?.let {
                Text(
                    stringResource(Res.string.reputation_tier_floor, it.protocolName, it.range.first),
                    style = Tc.type.numericMicro,
                    color = Tc.colors.inkTertiary,
                )
            }
        }
    }
}

@Composable
internal fun RepaymentHistoryCard(loan: Loan) {
    TcCard {
        if (loan.state == LoanState.REPAID) {
            TcCardHeader(
                stringResource(Res.string.loan_repayment_history),
                note = stringResource(Res.string.loan_one_payment),
            )
            TcGap(Tc.dimens.sectionGap)
            TcIconRow(
                title = stringResource(Res.string.loan_full_repayment),
                // The API records no settlement date or block, so this states the term the
                // loan ran rather than inventing a repayment timestamp.
                subtitle = stringResource(
                    Res.string.loan_term_window,
                    loan.openedAt?.shortDate() ?: "\u2014",
                    loan.deadline.shortDate(),
                ),
                icon = "✓",
                tone = TcTone.SUCCESS,
                trailingPrimary = loan.principal.money(),
                trailingPrimaryTone = TcTone.SUCCESS,
            )
        } else {
            TcCardHeader(
                stringResource(Res.string.loan_repayment_history),
                note = stringResource(Res.string.loan_zero_payments),
            )
            TcEmptyState(
                icon = "⧗",
                title = stringResource(Res.string.loan_no_repayments_title),
                body = stringResource(Res.string.loan_no_repayments_body),
            )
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
@Composable
internal fun Loan.lifecycleSteps(): List<LifecycleStep> {
    fun state(step: LoanState): StepState = when {
        step == this.state -> StepState.CURRENT
        step.ordinal < this.state.ordinal || (isSettled && step == LoanState.ACTIVE) -> StepState.DONE
        else -> StepState.PENDING
    }
    return listOf(
        LifecycleStep(stringResource(Res.string.loan_step_requested), openedAt?.shortDate() ?: "—", StepState.DONE),
        LifecycleStep(
            stringResource(Res.string.label_active),
            if (state(LoanState.ACTIVE) == StepState.CURRENT) remainingLabel() else "—",
            state(LoanState.ACTIVE),
        ),
        LifecycleStep(
            stringResource(Res.string.loan_step_grace),
            if (state(LoanState.GRACE) == StepState.CURRENT) remainingLabel() else "—",
            state(LoanState.GRACE),
        ),
        LifecycleStep(stringResource(Res.string.loan_state_defaulted), state = state(LoanState.DEFAULTED)),
        LifecycleStep(
            stringResource(Res.string.loan_state_repaid),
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

/** stringResource(Res.string.loan_note_within_term) / stringResource(Res.string.loan_note_past_deadline) / stringResource(Res.string.loan_note_settled) — the accrual card's note. */
@Composable
internal fun Loan.elapsedNote(): String = when {
    isSettled -> stringResource(Res.string.loan_note_settled)
    (
        remaining(
            credit.trace.feature.now(),
        ) ?: kotlin.time.Duration.ZERO
        ).isNegative() -> stringResource(Res.string.loan_note_past_deadline)
    else -> stringResource(Res.string.loan_note_within_term)
}

/** Why the projected score change is what it is — stated, not left as a bare number. */
@Composable
internal fun LoanDetailUiState.scoreNote(): String = stringResource(
    when {
        loan.needsAttention -> Res.string.loan_score_note_default
        loan.isSettled -> Res.string.loan_score_note_awarded
        else -> Res.string.loan_score_note_projected
    },
)
